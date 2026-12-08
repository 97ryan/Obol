package app.obol.domain.math

import app.obol.domain.model.BudgetPaceStatus
import app.obol.domain.model.Category
import app.obol.domain.model.CategoryType
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.RecurrenceUnit
import app.obol.domain.model.RecurringBillingMode
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
            Category(id = 2L, name = "Health", iconKey = "favorite", type = CategoryType.EXPENSE),
            Category(id = 3L, name = "Subscriptions", iconKey = "subscriptions", type = CategoryType.EXPENSE)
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
                isActive = true
            ),
            PeriodicExpense(
                id = 11L,
                name = "Music Streaming",
                totalCost = BigDecimal("11.99"),
                intervalValue = BigDecimal("1"),
                intervalUnit = RecurrenceUnit.MONTHS,
                categoryId = 3L,
                startDate = LocalDate.of(2026, 4, 1),
                isActive = true
            )
        )

        val summary = BudgetCalculator.calculateMonthlySummary(
            month = month,
            today = today,
            budgetCap = BigDecimal("1000.00"),
            transactions = transactions,
            periodicExpenses = periodics,
            categories = categories,
            currency = usd,
            recurringBillingMode = RecurringBillingMode.SPREAD_MONTHLY
        )

        assertEquals(BigDecimal("250.00"), summary.oneOffExpenses)
        assertEquals(2, summary.oneOffExpenseCount)
        assertEquals(2, summary.activePeriodicCount)
        assertEquals(BigDecimal("26.28"), summary.amortizedExpenses)
        assertEquals(BigDecimal("276.28"), summary.totalSpent)
        assertEquals(BigDecimal("723.72"), summary.remainingBudget)
        assertEquals(BigDecimal("3000.00"), summary.totalIncome)
        assertEquals(BigDecimal("2723.72"), summary.netCashflow)
        assertEquals(BudgetPaceStatus.ON_TRACK, summary.paceStatus)

        assertEquals(4, summary.categoryBreakdowns.size)
        val uncategorized = summary.categoryBreakdowns.first { it.isUncategorized }
        assertEquals("Uncategorized", uncategorized.categoryName)
        assertEquals(BigDecimal("50.00"), uncategorized.oneOffAmount)
        assertEquals(BigDecimal("0.00"), uncategorized.amortizedAmount)

        val health = summary.categoryBreakdowns.first { it.categoryId == 2L }
        assertEquals(BigDecimal("0.00"), health.oneOffAmount)
        assertEquals(BigDecimal("14.29"), health.amortizedAmount)

        val subs = summary.categoryBreakdowns.first { it.categoryId == 3L }
        assertEquals("Subscriptions", subs.categoryName)
        assertEquals(BigDecimal("11.99"), subs.amortizedAmount)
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

    @Test
    fun `day 1 fixed recurring costs do not trigger false ahead-of-pace alarm`() {
        val month = YearMonth.of(2026, 6)
        val dayOne = LocalDate.of(2026, 6, 1)
        val periodics = listOf(
            PeriodicExpense(
                id = 1L,
                name = "Rent & Bills",
                totalCost = BigDecimal("900.00"),
                intervalValue = BigDecimal("1"),
                intervalUnit = RecurrenceUnit.MONTHS,
                startDate = LocalDate.of(2026, 1, 1),
                isActive = true
            )
        )

        val summary = BudgetCalculator.calculateMonthlySummary(
            month = month,
            today = dayOne,
            budgetCap = BigDecimal("2000.00"),
            transactions = emptyList(),
            periodicExpenses = periodics,
            categories = emptyList(),
            currency = usd
        )

        assertEquals(BudgetPaceStatus.ON_TRACK, summary.paceStatus)
        assertEquals(BigDecimal("900.00"), summary.projectedMonthEndSpend)
    }

    @Test
    fun `high discretionary spending triggers AHEAD_OF_PACE and computes projectedMonthEndSpend`() {
        val month = YearMonth.of(2026, 6) // 30 days
        val today = LocalDate.of(2026, 6, 10) // elapsedDays = 10 (33.3% through month)
        val periodics = listOf(
            PeriodicExpense(
                id = 1L,
                name = "Internet",
                totalCost = BigDecimal("100.00"),
                intervalValue = BigDecimal("1"),
                intervalUnit = RecurrenceUnit.MONTHS,
                startDate = LocalDate.of(2026, 1, 1),
                isActive = true
            )
        )
        // Discretionary cap = 1000 - 100 = 900.
        // Spending 600 one-off by day 10 = 66.7% of discretionary cap (> 33.3% + 5%) -> AHEAD_OF_PACE.
        // Projected one-off = 600 * 30 / 10 = 1800; projected total = 100 + 1800 = 1900.00.
        val transactions = listOf(
            Transaction(
                id = 1L,
                amount = BigDecimal("600.00"),
                type = TransactionType.EXPENSE,
                date = LocalDate.of(2026, 6, 5)
            )
        )

        val summary = BudgetCalculator.calculateMonthlySummary(
            month = month,
            today = today,
            budgetCap = BigDecimal("1000.00"),
            transactions = transactions,
            periodicExpenses = periodics,
            categories = emptyList(),
            currency = usd
        )

        assertEquals(BudgetPaceStatus.AHEAD_OF_PACE, summary.paceStatus)
        assertEquals(BigDecimal("1900.00"), summary.projectedMonthEndSpend)
    }

    @Test
    fun `past month excludes recurring items started in later months`() {
        val may = YearMonth.of(2026, 5)
        val today = LocalDate.of(2026, 6, 15)
        val periodics = listOf(
            PeriodicExpense(
                id = 1L,
                name = "Started in June",
                totalCost = BigDecimal("100.00"),
                intervalValue = BigDecimal("1"),
                intervalUnit = RecurrenceUnit.MONTHS,
                startDate = LocalDate.of(2026, 6, 1),
                isActive = true
            ),
            PeriodicExpense(
                id = 2L,
                name = "Started in April",
                totalCost = BigDecimal("25.00"),
                intervalValue = BigDecimal("1"),
                intervalUnit = RecurrenceUnit.MONTHS,
                startDate = LocalDate.of(2026, 4, 15),
                isActive = true
            )
        )

        val maySummary = BudgetCalculator.calculateMonthlySummary(
            month = may,
            today = today,
            budgetCap = BigDecimal("1000.00"),
            transactions = emptyList(),
            periodicExpenses = periodics,
            categories = emptyList(),
            currency = usd,
            recurringBillingMode = RecurringBillingMode.SPREAD_MONTHLY
        )

        assertEquals(1, maySummary.activePeriodicCount)
        assertEquals(BigDecimal("25.00"), maySummary.amortizedExpenses)
        assertEquals(BigDecimal("25.00"), maySummary.projectedMonthEndSpend)
    }

    @Test
    fun `BILLED_MONTHS_ONLY charges dated annual only in renewal month and auto-smooths undated non-monthly`() {
        val categories = listOf(
            Category(id = 1L, name = "Subscriptions", iconKey = "subscriptions", type = CategoryType.EXPENSE),
            Category(id = 2L, name = "Health", iconKey = "favorite", type = CategoryType.EXPENSE)
        )
        val periodics = listOf(
            PeriodicExpense(
                id = 10L,
                name = "Annual Suite",
                totalCost = BigDecimal("120.00"),
                intervalValue = BigDecimal("1"),
                intervalUnit = RecurrenceUnit.YEARS,
                categoryId = 1L,
                startDate = LocalDate.of(2026, 6, 10),
                isActive = true
            ),
            PeriodicExpense(
                id = 11L,
                name = "Supplements (Undated)",
                totalCost = BigDecimal("50.00"),
                intervalValue = BigDecimal("3.5"),
                intervalUnit = RecurrenceUnit.MONTHS,
                categoryId = 2L,
                startDate = null,
                isActive = true
            ),
            PeriodicExpense(
                id = 12L,
                name = "Music Monthly",
                totalCost = BigDecimal("12.00"),
                intervalValue = BigDecimal("1"),
                intervalUnit = RecurrenceUnit.MONTHS,
                categoryId = 1L,
                startDate = null,
                isActive = true
            )
        )

        // June 2026: Annual ($120) + Undated Supplements ($14.29) + Monthly Music ($12) = $146.29
        val juneSummary = BudgetCalculator.calculateMonthlySummary(
            month = YearMonth.of(2026, 6),
            today = LocalDate.of(2026, 6, 15),
            budgetCap = BigDecimal("1000.00"),
            transactions = emptyList(),
            periodicExpenses = periodics,
            categories = categories,
            currency = usd,
            recurringBillingMode = RecurringBillingMode.BILLED_MONTHS_ONLY
        )
        assertEquals(3, juneSummary.activePeriodicCount)
        assertEquals(BigDecimal("146.29"), juneSummary.amortizedExpenses)
        val juneSubs = juneSummary.categoryBreakdowns.first { it.categoryId == 1L }
        assertEquals(BigDecimal("132.00"), juneSubs.amortizedAmount)

        // July 2026: Annual ($0!) + Undated Supplements ($14.29) + Monthly Music ($12) = $26.29
        val julySummary = BudgetCalculator.calculateMonthlySummary(
            month = YearMonth.of(2026, 7),
            today = LocalDate.of(2026, 7, 15),
            budgetCap = BigDecimal("1000.00"),
            transactions = emptyList(),
            periodicExpenses = periodics,
            categories = categories,
            currency = usd,
            recurringBillingMode = RecurringBillingMode.BILLED_MONTHS_ONLY
        )
        assertEquals(2, julySummary.activePeriodicCount)
        assertEquals(BigDecimal("26.29"), julySummary.amortizedExpenses)
        assertEquals(BigDecimal("973.71"), julySummary.remainingBudget)

        val julyHealth = julySummary.categoryBreakdowns.first { it.categoryId == 2L }
        assertEquals(1, julyHealth.periodicImpacts.size)
        assertTrue(julyHealth.periodicImpacts[0].isUndatedFallback)

        val julySubs = julySummary.categoryBreakdowns.first { it.categoryId == 1L }
        assertEquals(BigDecimal("12.00"), julySubs.amortizedAmount)
        assertFalse(julySubs.periodicImpacts[0].isUndatedFallback)
    }
}
