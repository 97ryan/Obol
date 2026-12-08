package app.obol.domain.math

import app.obol.domain.model.BudgetPaceStatus
import app.obol.domain.model.Category
import app.obol.domain.model.CategorySpending
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.MonthlyBudgetSummary
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.PeriodicMonthImpact
import app.obol.domain.model.RecurringBillingMode
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

object BudgetCalculator {

    private val HUNDRED = BigDecimal("100")
    private val NEAR_LIMIT_THRESHOLD = BigDecimal("85")
    private val PACE_TOLERANCE = BigDecimal("5")
    private val MC = MathContext.DECIMAL128

    fun calculateMonthlySummary(
        month: YearMonth,
        today: LocalDate,
        budgetCap: BigDecimal,
        transactions: List<Transaction>,
        periodicExpenses: List<PeriodicExpense>,
        categories: List<Category>,
        currency: CurrencySpec,
        recurringBillingMode: RecurringBillingMode = RecurringBillingMode.SPREAD_MONTHLY
    ): MonthlyBudgetSummary {
        val scale = currency.fractionDigits
        val zero = BigDecimal.ZERO.setScale(scale, RoundingMode.HALF_UP)

        val monthTransactions = transactions.filter { YearMonth.from(it.date) == month }
        val expenseTransactions = monthTransactions.filter { it.type == TransactionType.EXPENSE }
        val incomeTransactions = monthTransactions.filter { it.type == TransactionType.INCOME }

        val oneOffExpenses = expenseTransactions.fold(zero) { acc, tx ->
            acc.add(tx.amount.setScale(scale, RoundingMode.HALF_UP))
        }
        val totalIncome = incomeTransactions.fold(zero) { acc, tx ->
            acc.add(tx.amount.setScale(scale, RoundingMode.HALF_UP))
        }
        val periodicImpacts = AmortizationCalculator.monthlyImpacts(
            items = periodicExpenses,
            month = month,
            billingMode = recurringBillingMode,
            scale = scale
        )
        val amortizedExpenses = AmortizationCalculator.totalMonthlyImpact(periodicImpacts, scale)

        val totalSpent = oneOffExpenses.add(amortizedExpenses)
        val normalizedCap = budgetCap.max(BigDecimal.ZERO).setScale(scale, RoundingMode.HALF_UP)
        val remainingBudget = normalizedCap.subtract(totalSpent)
        val netCashflow = totalIncome.subtract(totalSpent)

        val percentUsed = ratioPercent(totalSpent, normalizedCap)
        val oneOffPercent = ratioPercent(oneOffExpenses, normalizedCap)
        val amortizedPercent = ratioPercent(amortizedExpenses, normalizedCap)

        val daysInMonth = month.lengthOfMonth()
        val elapsedDays = when {
            YearMonth.from(today) > month -> daysInMonth
            YearMonth.from(today) < month -> 0
            else -> today.dayOfMonth.coerceIn(1, daysInMonth)
        }
        val pacePercentOfMonth = if (daysInMonth > 0) {
            BigDecimal(elapsedDays)
                .multiply(HUNDRED, MC)
                .divide(BigDecimal(daysInMonth), 1, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }

        val discretionaryCap = normalizedCap.subtract(amortizedExpenses)
        val variablePercentUsed = ratioPercent(oneOffExpenses, discretionaryCap)

        val paceStatus = when {
            normalizedCap <= BigDecimal.ZERO -> BudgetPaceStatus.NO_BUDGET_SET
            totalSpent > normalizedCap -> BudgetPaceStatus.OVER_BUDGET
            percentUsed >= NEAR_LIMIT_THRESHOLD -> BudgetPaceStatus.NEAR_LIMIT
            YearMonth.from(today) == month &&
                discretionaryCap > BigDecimal.ZERO &&
                variablePercentUsed > pacePercentOfMonth.add(PACE_TOLERANCE) ->
                BudgetPaceStatus.AHEAD_OF_PACE
            else -> BudgetPaceStatus.ON_TRACK
        }

        val projectedMonthEndSpend = if (YearMonth.from(today) == month && elapsedDays > 0) {
            if (oneOffExpenses <= BigDecimal.ZERO) {
                amortizedExpenses
            } else {
                amortizedExpenses.add(
                    oneOffExpenses
                        .multiply(BigDecimal(daysInMonth), MC)
                        .divide(BigDecimal(elapsedDays), MC)
                        .setScale(scale, RoundingMode.HALF_UP)
                )
            }
        } else {
            totalSpent
        }

        val remainingDaysInclusive = when {
            YearMonth.from(today) > month -> 0
            YearMonth.from(today) < month -> daysInMonth
            else -> (daysInMonth - today.dayOfMonth + 1).coerceAtLeast(1)
        }
        val dailySafeSpend = if (remainingDaysInclusive <= 0 || remainingBudget <= BigDecimal.ZERO) {
            zero
        } else {
            remainingBudget
                .divide(BigDecimal(remainingDaysInclusive), MC)
                .setScale(scale, RoundingMode.HALF_UP)
        }

        val categoryBreakdowns = buildCategoryBreakdowns(
            expenseTransactions = expenseTransactions,
            periodicImpacts = periodicImpacts,
            categories = categories,
            totalSpent = totalSpent,
            scale = scale
        )

        return MonthlyBudgetSummary(
            month = month,
            budgetCap = normalizedCap,
            oneOffExpenses = oneOffExpenses,
            oneOffExpenseCount = expenseTransactions.size,
            activePeriodicCount = periodicImpacts.size,
            amortizedExpenses = amortizedExpenses,
            totalSpent = totalSpent,
            projectedMonthEndSpend = projectedMonthEndSpend,
            totalIncome = totalIncome,
            remainingBudget = remainingBudget,
            percentUsed = percentUsed,
            oneOffPercentOfBudget = oneOffPercent,
            amortizedPercentOfBudget = amortizedPercent,
            pacePercentOfMonth = pacePercentOfMonth,
            paceStatus = paceStatus,
            dailySafeSpend = dailySafeSpend,
            netCashflow = netCashflow,
            recurringBillingMode = recurringBillingMode,
            categoryBreakdowns = categoryBreakdowns
        )
    }

    private fun buildCategoryBreakdowns(
        expenseTransactions: List<Transaction>,
        periodicImpacts: List<PeriodicMonthImpact>,
        categories: List<Category>,
        totalSpent: BigDecimal,
        scale: Int
    ): List<CategorySpending> {
        val zero = BigDecimal.ZERO.setScale(scale, RoundingMode.HALF_UP)
        val categoryMap = categories.associateBy { it.id }

        // Group any transaction/periodic item whose categoryId is null or missing into Uncategorized (null key)
        fun resolvedCategoryId(rawId: Long?): Long? {
            return if (rawId != null && categoryMap.containsKey(rawId)) rawId else null
        }

        val txByCat = expenseTransactions.groupBy { resolvedCategoryId(it.categoryId) }
        val impactsByCat = periodicImpacts.groupBy { resolvedCategoryId(it.expense.categoryId) }
        val allKeys = (txByCat.keys + impactsByCat.keys).distinct()

        return allKeys.map { catId ->
            val cat = catId?.let { categoryMap[it] }
            val txs = txByCat[catId].orEmpty().sortedByDescending { it.date }
            val impacts = impactsByCat[catId].orEmpty()
                .sortedWith(compareByDescending<PeriodicMonthImpact> { it.amount }.thenBy { it.expense.name.lowercase() })

            val oneOff = txs.fold(zero) { acc, tx ->
                acc.add(tx.amount.setScale(scale, RoundingMode.HALF_UP))
            }
            val amortized = AmortizationCalculator.totalMonthlyImpact(impacts, scale)
            val total = oneOff.add(amortized)
            val share = ratioPercent(total, totalSpent)

            CategorySpending(
                categoryId = cat?.id,
                categoryName = cat?.name ?: "Uncategorized",
                iconKey = cat?.iconKey ?: "label",
                isUncategorized = cat == null,
                oneOffAmount = oneOff,
                amortizedAmount = amortized,
                totalAmount = total,
                shareOfSpendingPercent = share,
                transactions = txs,
                periodicItems = impacts.map { it.expense },
                periodicImpacts = impacts
            )
        }.sortedWith(
            compareByDescending<CategorySpending> { it.totalAmount }
                .thenBy { it.isUncategorized }
                .thenBy { it.categoryName.lowercase() }
        )
    }

    private fun ratioPercent(numerator: BigDecimal, denominator: BigDecimal): BigDecimal {
        if (denominator <= BigDecimal.ZERO || numerator <= BigDecimal.ZERO) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
        }
        return numerator
            .multiply(HUNDRED, MC)
            .divide(denominator, 1, RoundingMode.HALF_UP)
    }
}
