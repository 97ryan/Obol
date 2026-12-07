package app.obol.domain.math

import app.obol.domain.model.BudgetPaceStatus
import app.obol.domain.model.Category
import app.obol.domain.model.CategoryType
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.PeriodicKind
import app.obol.domain.model.RecurrenceUnit
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class BudgetCalculatorTest {

    private val usd = CurrencyCatalog.findByCode("USD")

    @Test
    fun `combines one-off and amortized spending without double counting and groups null category into Uncategorized`() {
        val month = YearMonth.of(2026, 6) // 30 days
        val today = LocalDate.of(2026, 6, 15) // 50.0% through month, 16 days remaining inclusive
        val categories = listOf(
            Category(id = 1L, name = "Food", iconKey = "restaurant", type = CategoryType.EXPENSE),
            Category(id = 2L, name = "Health", iconKey = "favorite", type = CategoryType.EXPENSE)
        )
        val transactions = listOf(
            Transaction(
                id = 1L,
                amount = BigDecimal("200.00"),
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                note = "Groceries",
                date = LocalDate.of(2026, 6, 5)
            ),
            Transaction(
                id = 2L,
                amount = BigDecimal("50.00"),
                type = TransactionType.EXPENSE,
                categoryId = null, // Logged in Simple Mode -> Uncategorized
                note = "Cash spend",
                date = LocalDate.of(2026, 6, 10)
            ),
            Transaction(
                id = 3L,
                amount = BigDecimal("3000.00"),
                type = TransactionType.INCOME,
                categoryId = null,
                note = "Paycheck",
                date = LocalDate.of(2026, 6, 1)
            ),
            // Different month should not appear in June one-off expenses
            Transaction(
                id = 4L,
                amount = BigDecimal("999.00"),
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                note = "May rent",
                date = LocalDate.of(2026, 5, 28)
            )
        )
        val periodics = listOf(
            PeriodicExpense(
                id = 10L,
                name = "Supplements",
                totalCost = BigDecimal("50.00"),
                intervalValue = BigDecimal("3.5"),
                intervalUnit = RecurrenceUnit.MONTHS,
                categoryId = 2L,
                startDate = LocalDate.of(2026, 4, 1),
                isActive = true,
                kind = PeriodicKind.PERIODIC
            ),
            PeriodicExpense(
                id = 11L,
                name = "Music Streaming",
                totalCost = BigDecimal("11.99"),
                intervalValue = BigDecimal("1"),
                intervalUnit = RecurrenceUnit.MONTHS,
                categoryId = 2L,
                startDate = LocalDate.of(2026, 4, 1),
                isActive = true,
                kind = PeriodicKind.SUBSCRIPTION
            )
        )

        val summary = BudgetCalculator.calculateMonthlySummary(
            month = month,
            today = today,
            budgetCap = BigDecimal("1000.00"),
            transactions = transactions,
            periodicExpenses = periodics,
            categories = categories,
            currency = usd
        )

        assertEquals(BigDecimal("250.00"), summary.oneOffExpenses)
        assertEquals(2, summary.oneOffExpenseCount)
        assertEquals(BigDecimal("14.29"), summary.periodicOnlyExpenses)
        assertEquals(BigDecimal("11.99"), summary.subscriptionExpenses)
        assertEquals(1, summary.activePeriodicCount)
        assertEquals(1, summary.activeSubscriptionCount)
        assertEquals(BigDecimal("26.28"), summary.amortizedExpenses)
        assertEquals(BigDecimal("276.28"), summary.totalSpent)
        assertEquals(BigDecimal("723.72"), summary.remainingBudget)
        assertEquals(BigDecimal("3000.00"), summary.totalIncome)
        assertEquals(BigDecimal("2723.72"), summary.netCashflow)
        assertEquals(BudgetPaceStatus.ON_TRACK, summary.paceStatus)

        assertEquals(3, summary.categoryBreakdowns.size)
        val uncategorized = summary.categoryBreakdowns.first { it.isUncategorized }
        assertEquals("Uncategorized", uncategorized.categoryName)
        assertEquals(BigDecimal("50.00"), uncategorized.oneOffAmount)
        assertEquals(BigDecimal("0.00"), uncategorized.amortizedAmount)

        val health = summary.categoryBreakdowns.first { it.categoryId == 2L }
        assertEquals(BigDecimal("0.00"), health.oneOffAmount)
        assertEquals(BigDecimal("26.28"), health.amortizedAmount)
    }

    @Test
    fun `over budget sets OVER_BUDGET status and zero daily safe spend`() {
        val month = YearMonth.of(2026, 6)
        val today = LocalDate.of(2026, 6, 10)
        val transactions = listOf(
            Transaction(
                id = 1L,
                amount = BigDecimal("600.00"),
                type = TransactionType.EXPENSE,
                categoryId = null,
                date = LocalDate.of(2026, 6, 3)
            )
        )

        val summary = BudgetCalculator.calculateMonthlySummary(
            month = month,
            today = today,
            budgetCap = BigDecimal("500.00"),
            transactions = transactions,
            periodicExpenses = emptyList(),
            categories = emptyList(),
            currency = usd
        )

        assertEquals(BigDecimal("-100.00"), summary.remainingBudget)
        assertEquals(BudgetPaceStatus.OVER_BUDGET, summary.paceStatus)
        assertEquals(BigDecimal("0.00"), summary.dailySafeSpend)
        assertTrue(summary.percentUsed > BigDecimal("100"))
    }
}
