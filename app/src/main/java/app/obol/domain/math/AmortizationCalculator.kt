package app.obol.domain.math

import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.RecurrenceUnit
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

object AmortizationCalculator {

    /**
     * Exact average days per month (365.25 / 12 = 30.4375).
     */
    val DAYS_PER_MONTH: BigDecimal = BigDecimal("30.4375")
    val DAYS_PER_WEEK: BigDecimal = BigDecimal("7")
    val MONTHS_PER_YEAR: BigDecimal = BigDecimal("12")

    private val HIGH_PRECISION: MathContext = MathContext.DECIMAL128

    /**
     * Converts an arbitrary recurrence interval into equivalent decimal months.
     */
    fun intervalToMonths(intervalValue: BigDecimal, unit: RecurrenceUnit): BigDecimal {
        if (intervalValue <= BigDecimal.ZERO) return BigDecimal.ZERO
        return when (unit) {
            RecurrenceUnit.MONTHS -> intervalValue
            RecurrenceUnit.WEEKS ->
                intervalValue.multiply(DAYS_PER_WEEK, HIGH_PRECISION)
                    .divide(DAYS_PER_MONTH, HIGH_PRECISION)
            RecurrenceUnit.DAYS ->
                intervalValue.divide(DAYS_PER_MONTH, HIGH_PRECISION)
            RecurrenceUnit.YEARS ->
                intervalValue.multiply(MONTHS_PER_YEAR, HIGH_PRECISION)
        }
    }

    /**
     * Computes: Monthly Cost = Total Cost / Interval in Months,
     * rounded to the target currency's fraction digits using HALF_UP.
     *
     * Example: $50 / 3.5 months = $14.29/month.
     */
    fun monthlyEquivalent(
        totalCost: BigDecimal,
        intervalValue: BigDecimal,
        unit: RecurrenceUnit,
        scale: Int = 2
    ): BigDecimal {
        if (totalCost <= BigDecimal.ZERO || intervalValue <= BigDecimal.ZERO) {
            return BigDecimal.ZERO.setScale(scale, RoundingMode.HALF_UP)
        }
        val months = intervalToMonths(intervalValue, unit)
        if (months <= BigDecimal.ZERO) {
            return BigDecimal.ZERO.setScale(scale, RoundingMode.HALF_UP)
        }
        return totalCost
            .divide(months, HIGH_PRECISION)
            .setScale(scale, RoundingMode.HALF_UP)
    }

    fun monthlyEquivalent(expense: PeriodicExpense, scale: Int = 2): BigDecimal {
        return monthlyEquivalent(
            totalCost = expense.totalCost,
            intervalValue = expense.intervalValue,
            unit = expense.intervalUnit,
            scale = scale
        )
    }

    fun annualEquivalent(monthlyAmount: BigDecimal, scale: Int = 2): BigDecimal {
        return monthlyAmount
            .multiply(MONTHS_PER_YEAR, HIGH_PRECISION)
            .setScale(scale, RoundingMode.HALF_UP)
    }

    /**
     * Sums the rounded monthly equivalents of all active periodic expenses so individual rows
     * reconcile exactly with the total amortized expenditure displayed in the UI.
     */
    fun totalMonthlyAmortized(items: List<PeriodicExpense>, scale: Int = 2): BigDecimal {
        val zero = BigDecimal.ZERO.setScale(scale, RoundingMode.HALF_UP)
        return items.asSequence()
            .filter { it.isActive }
            .map { monthlyEquivalent(it, scale) }
            .fold(zero) { acc, item -> acc.add(item) }
    }
}
