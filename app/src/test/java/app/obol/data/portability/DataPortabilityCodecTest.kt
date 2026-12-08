package app.obol.data.portability

import app.obol.domain.model.Category
import app.obol.domain.model.CategoryType
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.RecurrenceUnit
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import app.obol.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

class DataPortabilityCodecTest {

    private val samplePrefs = UserPreferences(
        monthlyBudgetCap = BigDecimal("2500.00"),
        complexityMode = ComplexityMode.DETAILED,
        currencyCode = "CAD"
    )

    private val sampleCategories = listOf(
        Category(id = 1L, name = "Food", iconKey = "restaurant", type = CategoryType.EXPENSE, sortOrder = 1),
        Category(id = 2L, name = "Health / Supplements", iconKey = "favorite", type = CategoryType.EXPENSE, sortOrder = 2),
        Category(id = 3L, name = "Subscriptions", iconKey = "subscriptions", type = CategoryType.EXPENSE, sortOrder = 3)
    )

    private val sampleTransactions = listOf(
        Transaction(
            id = 10L,
            amount = BigDecimal("42.75"),
            type = TransactionType.EXPENSE,
            categoryId = 1L,
            note = "Coffee, pastries & \"snacks\"",
            date = LocalDate.of(2026, 6, 12),
            createdAtEpochMillis = 1700000000000L
        ),
        Transaction(
            id = 11L,
            amount = BigDecimal("1500.00"),
            type = TransactionType.INCOME,
            categoryId = null,
            note = "Paycheck",
            date = LocalDate.of(2026, 6, 1),
            createdAtEpochMillis = 1700000000001L
        )
    )

    private val samplePeriodics = listOf(
        PeriodicExpense(
            id = 20L,
            name = "Vitamin D & Omega-3",
            totalCost = BigDecimal("50.00"),
            intervalValue = BigDecimal("3.5"),
            intervalUnit = RecurrenceUnit.MONTHS,
            categoryId = 2L,
            startDate = LocalDate.of(2026, 5, 1),
            note = "Refill cycle",
            isActive = true,
            createdAtEpochMillis = 1700000000002L
        ),
        PeriodicExpense(
            id = 21L,
            name = "Cloud Storage",
            totalCost = BigDecimal("2.99"),
            intervalValue = BigDecimal("1"),
            intervalUnit = RecurrenceUnit.MONTHS,
            categoryId = 3L,
            startDate = LocalDate.of(2026, 5, 1),
            note = "Monthly plan",
            isActive = true,
            createdAtEpochMillis = 1700000000003L
        )
    )

    @Test
    fun `JSON round trip preserves preferences, categories, transactions, and periodic expenses`() {
        val encoded = DataPortabilityCodec.encodeJson(
            preferences = samplePrefs,
            categories = sampleCategories,
            transactions = sampleTransactions,
            periodicExpenses = samplePeriodics,
            exportedAt = Instant.parse("2026-06-15T12:00:00Z")
        )
        val decoded = DataPortabilityCodec.decodeJson(encoded)

        assertEquals(0, decoded.skippedRows)
        assertEquals("2500.00", decoded.preferences?.monthlyBudgetCap)
        assertEquals("CAD", decoded.preferences?.currencyCode)
        assertEquals(3, decoded.categories.size)
        assertEquals(2, decoded.transactions.size)
        assertEquals(2, decoded.periodicExpenses.size)

        assertEquals(BigDecimal("42.75"), decoded.transactions[0].amount)
        assertEquals("Coffee, pastries & \"snacks\"", decoded.transactions[0].note)
        assertEquals(1L, decoded.transactions[0].categoryId)
        assertNull(decoded.transactions[1].categoryId)

        assertEquals(BigDecimal("3.5"), decoded.periodicExpenses[0].intervalValue)
        assertEquals(RecurrenceUnit.MONTHS, decoded.periodicExpenses[0].intervalUnit)
        assertEquals(3L, decoded.periodicExpenses[1].categoryId)
    }

    @Test
    fun `CSV round trip handles commas, quotes, null category, and periodic rows`() {
        val csv = DataPortabilityCodec.encodeCsv(
            categories = sampleCategories,
            transactions = sampleTransactions,
            periodicExpenses = samplePeriodics
        )
        val decoded = DataPortabilityCodec.decodeCsv(csv)

        assertEquals(0, decoded.skippedRows)
        assertEquals(2, decoded.transactions.size)
        assertEquals(2, decoded.periodicExpenses.size)

        val firstTx = decoded.transactions[0]
        assertEquals(BigDecimal("42.75"), firstTx.amount)
        assertEquals("Coffee, pastries & \"snacks\"", firstTx.note)
        val resolvedFoodCat = decoded.categories.first { it.name == "Food" }
        assertEquals(resolvedFoodCat.id, firstTx.categoryId)

        val secondTx = decoded.transactions[1]
        assertNull(secondTx.categoryId)

        val periodic = decoded.periodicExpenses[0]
        assertEquals("Vitamin D & Omega-3", periodic.name)
        assertEquals(BigDecimal("50.00"), periodic.totalCost)
        assertEquals(BigDecimal("3.5"), periodic.intervalValue)
        assertEquals(RecurrenceUnit.MONTHS, periodic.intervalUnit)
        assertEquals("Refill cycle", periodic.note)

        val subsCat = decoded.categories.first { it.name == "Subscriptions" }
        assertEquals(subsCat.id, decoded.periodicExpenses[1].categoryId)
    }

    @Test
    fun `v1_1_0 JSON and CSV exports with extra kind field still import cleanly`() {
        val v110Json = """
            {
              "schemaVersion": 1,
              "exportedAt": "2026-12-07T00:00:00Z",
              "categories": [
                {"id": 1, "name": "Subscriptions", "iconKey": "subscriptions", "type": "EXPENSE"}
              ],
              "transactions": [],
              "periodicExpenses": [
                {
                  "id": 2,
                  "name": "Music",
                  "totalCost": "10.99",
                  "intervalValue": "1",
                  "intervalUnit": "MONTHS",
                  "categoryId": 1,
                  "startDate": "2026-12-01",
                  "isActive": true,
                  "kind": "SUBSCRIPTION"
                }
              ]
            }
        """.trimIndent()
        val decodedJson = DataPortabilityCodec.decodeJson(v110Json)
        assertEquals(0, decodedJson.skippedRows)
        assertEquals(1, decodedJson.periodicExpenses.size)
        assertEquals(1L, decodedJson.periodicExpenses[0].categoryId)

        val v110Csv = """
            record_type,date,type,name_or_note,amount,category,interval_value,interval_unit,is_active,note,kind
            PERIODIC,2026-12-01,EXPENSE,Music,10.99,Subscriptions,1,MONTHS,true,,SUBSCRIPTION
        """.trimIndent()
        val decodedCsv = DataPortabilityCodec.decodeCsv(v110Csv)
        assertEquals(0, decodedCsv.skippedRows)
        assertEquals(1, decodedCsv.periodicExpenses.size)
        assertEquals("Music", decodedCsv.periodicExpenses[0].name)
    }

    @Test
    fun `JSON and CSV preserve undated periodic expenses and recurringBillingMode preference`() {
        val undated = PeriodicExpense(
            id = 30L,
            name = "Filter Pack",
            totalCost = BigDecimal("36.00"),
            intervalValue = BigDecimal("4"),
            intervalUnit = RecurrenceUnit.MONTHS,
            categoryId = 2L,
            startDate = null,
            note = "No fixed renewal day"
        )
        val prefs = samplePrefs.copy(
            recurringBillingMode = app.obol.domain.model.RecurringBillingMode.BILLED_MONTHS_ONLY
        )

        val json = DataPortabilityCodec.encodeJson(
            preferences = prefs,
            categories = sampleCategories,
            transactions = emptyList(),
            periodicExpenses = listOf(undated),
            exportedAt = Instant.parse("2026-12-08T00:00:00Z")
        )
        val decodedJson = DataPortabilityCodec.decodeJson(json)
        assertEquals(0, decodedJson.skippedRows)
        assertEquals("BILLED_MONTHS_ONLY", decodedJson.preferences?.recurringBillingMode)
        assertEquals(1, decodedJson.periodicExpenses.size)
        assertNull(decodedJson.periodicExpenses[0].startDate)

        val csv = DataPortabilityCodec.encodeCsv(
            categories = sampleCategories,
            transactions = emptyList(),
            periodicExpenses = listOf(undated)
        )
        val decodedCsv = DataPortabilityCodec.decodeCsv(csv)
        assertEquals(0, decodedCsv.skippedRows)
        assertEquals(1, decodedCsv.periodicExpenses.size)
        assertEquals("Filter Pack", decodedCsv.periodicExpenses[0].name)
        assertNull(decodedCsv.periodicExpenses[0].startDate)
    }
}
