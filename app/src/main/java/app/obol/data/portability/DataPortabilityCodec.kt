package app.obol.data.portability

import app.obol.domain.model.Category
import app.obol.domain.model.CategoryType
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.PeriodicKind
import app.obol.domain.model.RecurrenceUnit
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import app.obol.domain.model.UserPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

enum class ImportMode {
    MERGE,
    REPLACE
}

@Serializable
data class ObolExportPayload(
    val schemaVersion: Int = 1,
    val exportedAt: String,
    val preferences: ExportedPreferences? = null,
    val categories: List<ExportedCategory> = emptyList(),
    val transactions: List<ExportedTransaction> = emptyList(),
    val periodicExpenses: List<ExportedPeriodicExpense> = emptyList()
)

@Serializable
data class ExportedPreferences(
    val monthlyBudgetCap: String,
    val complexityMode: String,
    val currencyCode: String
)

@Serializable
data class ExportedCategory(
    val id: Long,
    val name: String,
    val iconKey: String,
    val type: String,
    val isHidden: Boolean = false,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)

@Serializable
data class ExportedTransaction(
    val id: Long = 0L,
    val amount: String,
    val type: String,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val note: String = "",
    val date: String,
    val createdAtEpochMillis: Long = 0L
)

@Serializable
data class ExportedPeriodicExpense(
    val id: Long = 0L,
    val name: String,
    val totalCost: String,
    val intervalValue: String,
    val intervalUnit: String,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val startDate: String,
    val note: String = "",
    val isActive: Boolean = true,
    val kind: String = PeriodicKind.PERIODIC.name,
    val createdAtEpochMillis: Long = 0L
)

data class DecodedImportData(
    val preferences: ExportedPreferences? = null,
    val categories: List<Category>,
    val transactions: List<Transaction>,
    val periodicExpenses: List<PeriodicExpense>,
    val skippedRows: Int = 0
)

object DataPortabilityCodec {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private const val CSV_HEADER =
        "record_type,date,type,name_or_note,amount,category,interval_value,interval_unit,is_active,note,kind"

    fun encodeJson(
        preferences: UserPreferences,
        categories: List<Category>,
        transactions: List<Transaction>,
        periodicExpenses: List<PeriodicExpense>,
        exportedAt: Instant = Instant.now()
    ): String {
        val catNames = categories.associate { it.id to it.name }
        val payload = ObolExportPayload(
            schemaVersion = 1,
            exportedAt = exportedAt.toString(),
            preferences = ExportedPreferences(
                monthlyBudgetCap = preferences.monthlyBudgetCap.toPlainString(),
                complexityMode = preferences.complexityMode.name,
                currencyCode = preferences.currencyCode
            ),
            categories = categories.map { cat ->
                ExportedCategory(
                    id = cat.id,
                    name = cat.name,
                    iconKey = cat.iconKey,
                    type = cat.type.name,
                    isHidden = cat.isHidden,
                    isDefault = cat.isDefault,
                    sortOrder = cat.sortOrder
                )
            },
            transactions = transactions.map { tx ->
                ExportedTransaction(
                    id = tx.id,
                    amount = tx.amount.toPlainString(),
                    type = tx.type.name,
                    categoryId = tx.categoryId,
                    categoryName = tx.categoryId?.let { catNames[it] },
                    note = tx.note,
                    date = tx.date.toString(),
                    createdAtEpochMillis = tx.createdAtEpochMillis
                )
            },
            periodicExpenses = periodicExpenses.map { item ->
                ExportedPeriodicExpense(
                    id = item.id,
                    name = item.name,
                    totalCost = item.totalCost.toPlainString(),
                    intervalValue = item.intervalValue.toPlainString(),
                    intervalUnit = item.intervalUnit.name,
                    categoryId = item.categoryId,
                    categoryName = item.categoryId?.let { catNames[it] },
                    startDate = item.startDate.toString(),
                    note = item.note,
                    isActive = item.isActive,
                    kind = item.kind.name,
                    createdAtEpochMillis = item.createdAtEpochMillis
                )
            }
        )
        return json.encodeToString(ObolExportPayload.serializer(), payload)
    }

    fun decodeJson(rawJson: String): DecodedImportData {
        val payload = json.decodeFromString(ObolExportPayload.serializer(), rawJson)

        val categories = mutableListOf<Category>()
        val nameToSyntheticId = mutableMapOf<String, Long>()
        var nextSyntheticId = 1L

        payload.categories.forEach { cat ->
            val assignedId = if (cat.id != 0L) cat.id else nextSyntheticId++
            if (assignedId >= nextSyntheticId) nextSyntheticId = assignedId + 1
            val type = runCatching { CategoryType.valueOf(cat.type) }.getOrDefault(CategoryType.EXPENSE)
            categories += Category(
                id = assignedId,
                name = cat.name.trim().ifEmpty { "Category" },
                iconKey = cat.iconKey.ifBlank { "label" },
                type = type,
                isHidden = cat.isHidden,
                isDefault = cat.isDefault,
                sortOrder = cat.sortOrder
            )
            nameToSyntheticId[cat.name.trim().lowercase()] = assignedId
        }

        fun resolveCategory(catId: Long?, catName: String?, type: CategoryType): Long? {
            if (catId != null && categories.any { it.id == catId }) return catId
            val trimmed = catName?.trim().orEmpty()
            if (trimmed.isEmpty() || trimmed.equals("Uncategorized", ignoreCase = true)) return null
            val existing = nameToSyntheticId[trimmed.lowercase()]
            if (existing != null) return existing
            val syntheticId = nextSyntheticId++
            categories += Category(
                id = syntheticId,
                name = trimmed,
                iconKey = "label",
                type = type,
                isHidden = false,
                isDefault = false,
                sortOrder = categories.size + 1
            )
            nameToSyntheticId[trimmed.lowercase()] = syntheticId
            return syntheticId
        }

        var skipped = 0
        val transactions = payload.transactions.mapNotNull { tx ->
            val parsedAmount = runCatching { BigDecimal(tx.amount) }.getOrNull()
            val parsedDate = runCatching { LocalDate.parse(tx.date) }.getOrNull()
            val parsedType = runCatching { TransactionType.valueOf(tx.type) }.getOrNull()
            if (parsedAmount == null || parsedAmount <= BigDecimal.ZERO || parsedDate == null || parsedType == null) {
                skipped++
                null
            } else {
                val catType = if (parsedType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
                Transaction(
                    id = 0L,
                    amount = parsedAmount,
                    type = parsedType,
                    categoryId = resolveCategory(tx.categoryId, tx.categoryName, catType),
                    note = tx.note,
                    date = parsedDate,
                    createdAtEpochMillis = if (tx.createdAtEpochMillis > 0L) tx.createdAtEpochMillis else System.currentTimeMillis()
                )
            }
        }

        val periodics = payload.periodicExpenses.mapNotNull { item ->
            val parsedCost = runCatching { BigDecimal(item.totalCost) }.getOrNull()
            val parsedInterval = runCatching { BigDecimal(item.intervalValue) }.getOrNull()
            val parsedUnit = runCatching { RecurrenceUnit.valueOf(item.intervalUnit) }.getOrNull()
            val parsedDate = runCatching { LocalDate.parse(item.startDate) }.getOrNull()
            val parsedKind = runCatching { PeriodicKind.valueOf(item.kind) }.getOrDefault(PeriodicKind.PERIODIC)
            if (parsedCost == null || parsedCost <= BigDecimal.ZERO ||
                parsedInterval == null || parsedInterval <= BigDecimal.ZERO ||
                parsedUnit == null || parsedDate == null
            ) {
                skipped++
                null
            } else {
                PeriodicExpense(
                    id = 0L,
                    name = item.name.ifBlank { "Periodic Expense" },
                    totalCost = parsedCost,
                    intervalValue = parsedInterval,
                    intervalUnit = parsedUnit,
                    categoryId = resolveCategory(item.categoryId, item.categoryName, CategoryType.EXPENSE),
                    startDate = parsedDate,
                    note = item.note,
                    isActive = item.isActive,
                    kind = parsedKind,
                    createdAtEpochMillis = if (item.createdAtEpochMillis > 0L) item.createdAtEpochMillis else System.currentTimeMillis()
                )
            }
        }

        return DecodedImportData(
            preferences = payload.preferences,
            categories = categories,
            transactions = transactions,
            periodicExpenses = periodics,
            skippedRows = skipped
        )
    }

    fun encodeCsv(
        categories: List<Category>,
        transactions: List<Transaction>,
        periodicExpenses: List<PeriodicExpense>
    ): String {
        val catNames = categories.associate { it.id to it.name }
        val sb = StringBuilder()
        sb.appendLine(CSV_HEADER)

        transactions.forEach { tx ->
            val catName = tx.categoryId?.let { catNames[it] }.orEmpty()
            sb.appendLine(
                listOf(
                    "TRANSACTION",
                    tx.date.toString(),
                    tx.type.name,
                    tx.note,
                    tx.amount.toPlainString(),
                    catName,
                    "",
                    "",
                    "",
                    "",
                    ""
                ).joinToString(",") { escapeCsvField(it) }
            )
        }

        periodicExpenses.forEach { item ->
            val catName = item.categoryId?.let { catNames[it] }.orEmpty()
            sb.appendLine(
                listOf(
                    "PERIODIC",
                    item.startDate.toString(),
                    TransactionType.EXPENSE.name,
                    item.name,
                    item.totalCost.toPlainString(),
                    catName,
                    item.intervalValue.toPlainString(),
                    item.intervalUnit.name,
                    item.isActive.toString(),
                    item.note,
                    item.kind.name
                ).joinToString(",") { escapeCsvField(it) }
            )
        }

        return sb.toString()
    }

    fun decodeCsv(rawCsv: String): DecodedImportData {
        val rows = parseCsvRecords(rawCsv)
        if (rows.isEmpty()) {
            return DecodedImportData(
                categories = emptyList(),
                transactions = emptyList(),
                periodicExpenses = emptyList()
            )
        }

        val headerRow = rows.first()
        val hasHeader = headerRow.firstOrNull()?.trim()?.equals("record_type", ignoreCase = true) == true
        val dataRows = if (hasHeader) rows.drop(1) else rows

        val syntheticCategories = mutableListOf<Category>()
        val categoryNameToId = mutableMapOf<String, Long>()
        var nextCategoryId = 1L

        fun ensureCategory(name: String, type: CategoryType): Long? {
            val trimmed = name.trim()
            if (trimmed.isEmpty() || trimmed.equals("Uncategorized", ignoreCase = true)) return null
            val key = trimmed.lowercase()
            return categoryNameToId[key] ?: run {
                val id = nextCategoryId++
                syntheticCategories += Category(
                    id = id,
                    name = trimmed,
                    iconKey = "label",
                    type = type,
                    isHidden = false,
                    isDefault = false,
                    sortOrder = syntheticCategories.size + 1
                )
                categoryNameToId[key] = id
                id
            }
        }

        val transactions = mutableListOf<Transaction>()
        val periodics = mutableListOf<PeriodicExpense>()
        var skipped = 0

        for (cols in dataRows) {
            if (cols.all { it.isBlank() }) continue
            if (cols.size < 5) {
                skipped++
                continue
            }
            val recordType = cols.getOrNull(0)?.trim()?.uppercase().orEmpty()
            val date = runCatching { LocalDate.parse(cols.getOrNull(1)?.trim().orEmpty()) }.getOrNull()
            val typeStr = cols.getOrNull(2)?.trim()?.uppercase().orEmpty()
            val nameOrNote = cols.getOrNull(3) ?: ""
            val amount = runCatching { BigDecimal(cols.getOrNull(4)?.trim().orEmpty()) }.getOrNull()
            val categoryName = cols.getOrNull(5).orEmpty()

            if (date == null || amount == null || amount <= BigDecimal.ZERO) {
                skipped++
                continue
            }

            when (recordType) {
                "TRANSACTION" -> {
                    val txType = runCatching { TransactionType.valueOf(typeStr) }.getOrNull()
                    if (txType == null) {
                        skipped++
                    } else {
                        val catType = if (txType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
                        transactions += Transaction(
                            id = 0L,
                            amount = amount,
                            type = txType,
                            categoryId = ensureCategory(categoryName, catType),
                            note = nameOrNote,
                            date = date
                        )
                    }
                }
                "PERIODIC" -> {
                    val intervalVal = runCatching { BigDecimal(cols.getOrNull(6)?.trim().orEmpty()) }.getOrNull()
                    val intervalUnit = runCatching { RecurrenceUnit.valueOf(cols.getOrNull(7)?.trim()?.uppercase().orEmpty()) }.getOrNull()
                    val isActive = cols.getOrNull(8)?.trim()?.lowercase()?.let {
                        when (it) {
                            "false", "0", "no" -> false
                            else -> true
                        }
                    } ?: true
                    val note = cols.getOrNull(9) ?: ""
                    val kind = cols.getOrNull(10)?.trim()?.uppercase()
                        ?.takeIf { it.isNotEmpty() }
                        ?.let { runCatching { PeriodicKind.valueOf(it) }.getOrNull() }
                        ?: PeriodicKind.PERIODIC
                    if (intervalVal == null || intervalVal <= BigDecimal.ZERO || intervalUnit == null) {
                        skipped++
                    } else {
                        periodics += PeriodicExpense(
                            id = 0L,
                            name = nameOrNote.ifBlank { "Periodic Expense" },
                            totalCost = amount,
                            intervalValue = intervalVal,
                            intervalUnit = intervalUnit,
                            categoryId = ensureCategory(categoryName, CategoryType.EXPENSE),
                            startDate = date,
                            note = note,
                            isActive = isActive,
                            kind = kind
                        )
                    }
                }
                else -> skipped++
            }
        }

        return DecodedImportData(
            categories = syntheticCategories,
            transactions = transactions,
            periodicExpenses = periodics,
            skippedRows = skipped
        )
    }

    private fun escapeCsvField(field: String): String {
        val needsQuotes = field.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuotes) return field
        return "\"${field.replace("\"", "\"\"")}\""
    }

    /**
     * Stateful RFC 4180 CSV parser supporting quoted commas, doubled quotes, and embedded newlines.
     */
    private fun parseCsvRecords(input: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < input.length) {
            val ch = input[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < input.length && input[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentField.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < input.length && input[i + 1] == '\n') {
                            i++
                        }
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                        records.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                        records.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> currentField.append(ch)
                }
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            records.add(currentRow.toList())
        }

        return records
    }
}
