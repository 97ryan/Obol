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
        Category(id = 2L, name = "Health / Supplements", iconKey = "favorite", type = CategoryType.EXPENSE, sortOrder = 2)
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
        assertEquals(2, decoded.categories.size)
        assertEquals(2, decoded.transactions.size)
        assertEquals(1, decoded.periodicExpenses.size)

        assertEquals(BigDecimal("42.75"), decoded.transactions[0].amount)
        assertEquals("Coffee, pastries & \"snacks\"", decoded.transactions[0].note)
        assertEquals(1L, decoded.transactions[0].categoryId)
        assertNull(decoded.transactions[1].categoryId)

        assertEquals(BigDecimal("3.5"), decoded.periodicExpenses[0].intervalValue)
        assertEquals(RecurrenceUnit.MONTHS, decoded.periodicExpenses[0].intervalUnit)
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
        assertEquals(1, decoded.periodicExpenses.size)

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
    }
}
