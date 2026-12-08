package app.obol.data.portability

import android.content.Context
import android.net.Uri
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.RecurringBillingMode
import app.obol.domain.repository.ObolRepository
import app.obol.domain.repository.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.math.BigDecimal

data class PortabilitySummary(
    val transactionCount: Int,
    val periodicCount: Int,
    val categoryCount: Int,
    val skippedRows: Int = 0
)

class DataPortabilityManager(
    private val context: Context,
    private val repository: ObolRepository,
    private val preferencesRepository: PreferencesRepository
) {
    suspend fun exportToJsonUri(uri: Uri): Result<PortabilitySummary> = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = preferencesRepository.userPreferences.first()
            val (categories, transactions, periodics) = repository.getAllSnapshot()
            val encoded = DataPortabilityCodec.encodeJson(
                preferences = prefs,
                categories = categories,
                transactions = transactions,
                periodicExpenses = periodics
            )
            writeTextToUri(uri, encoded)
            PortabilitySummary(
                transactionCount = transactions.size,
                periodicCount = periodics.size,
                categoryCount = categories.size
            )
        }
    }

    suspend fun exportToCsvUri(uri: Uri): Result<PortabilitySummary> = withContext(Dispatchers.IO) {
        runCatching {
            val (categories, transactions, periodics) = repository.getAllSnapshot()
            val encoded = DataPortabilityCodec.encodeCsv(
                categories = categories,
                transactions = transactions,
                periodicExpenses = periodics
            )
            writeTextToUri(uri, encoded)
            PortabilitySummary(
                transactionCount = transactions.size,
                periodicCount = periodics.size,
                categoryCount = categories.size
            )
        }
    }

    suspend fun importFromJsonUri(uri: Uri, mode: ImportMode): Result<PortabilitySummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = readTextFromUri(uri)
            val decoded = DataPortabilityCodec.decodeJson(raw)
            applyImport(decoded, mode)
            if (mode == ImportMode.REPLACE) {
                decoded.preferences?.let { importedPrefs ->
                    runCatching { BigDecimal(importedPrefs.monthlyBudgetCap) }.getOrNull()?.let {
                        preferencesRepository.setMonthlyBudgetCap(it)
                    }
                    runCatching { ComplexityMode.valueOf(importedPrefs.complexityMode) }.getOrNull()?.let {
                        preferencesRepository.setComplexityMode(it)
                    }
                    importedPrefs.recurringBillingMode?.let { modeName ->
                        runCatching { RecurringBillingMode.valueOf(modeName) }.getOrNull()?.let { billingMode ->
                            preferencesRepository.setRecurringBillingMode(billingMode)
                        }
                    }
                    preferencesRepository.setCurrencyCode(importedPrefs.currencyCode)
                }
            }
            PortabilitySummary(
                transactionCount = decoded.transactions.size,
                periodicCount = decoded.periodicExpenses.size,
                categoryCount = decoded.categories.size,
                skippedRows = decoded.skippedRows
            )
        }
    }

    suspend fun importFromCsvUri(uri: Uri, mode: ImportMode): Result<PortabilitySummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = readTextFromUri(uri)
            val decoded = DataPortabilityCodec.decodeCsv(raw)
            applyImport(decoded, mode)
            PortabilitySummary(
                transactionCount = decoded.transactions.size,
                periodicCount = decoded.periodicExpenses.size,
                categoryCount = decoded.categories.size,
                skippedRows = decoded.skippedRows
            )
        }
    }

    private suspend fun applyImport(decoded: DecodedImportData, mode: ImportMode) {
        when (mode) {
            ImportMode.REPLACE -> repository.replaceAllData(
                categories = decoded.categories,
                transactions = decoded.transactions,
                periodicExpenses = decoded.periodicExpenses
            )
            ImportMode.MERGE -> repository.mergeImportedData(
                categories = decoded.categories,
                transactions = decoded.transactions,
                periodicExpenses = decoded.periodicExpenses
            )
        }
    }

    private fun writeTextToUri(uri: Uri, content: String) {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.bufferedWriter().use { writer ->
                writer.write(content)
            }
        } ?: error("Unable to open destination file for writing")
    }

    private fun readTextFromUri(uri: Uri): String {
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader().use { reader ->
                reader.readText()
            }
        } ?: error("Unable to open selected file for reading")
    }
}
