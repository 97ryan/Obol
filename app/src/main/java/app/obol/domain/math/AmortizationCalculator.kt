package app.obol.domain.math

import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.RecurrenceUnit
import app.obol.domain.model.RenewalInfo
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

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
     * Returns true when a periodic expense is active and has started on or before [month].
     */
    fun isApplicableInMonth(expense: PeriodicExpense, month: YearMonth): Boolean {
        return expense.isActive && !YearMonth.from(expense.startDate).isAfter(month)
    }

    /**
     * Computes the upcoming renewal date on or after [today] using exact whole calendar steps
     * for integer intervals and [DAYS_PER_MONTH] conversion for fractional intervals.
     */
    fun nextRenewalDate(expense: PeriodicExpense, today: LocalDate): LocalDate? {
        if (expense.intervalValue <= BigDecimal.ZERO) return null
        if (expense.startDate.isAfter(today)) return expense.startDate

        val normalized = expense.intervalValue.stripTrailingZeros()
        if (normalized.scale() <= 0) {
            val whole = normalized.toBigInteger().toLong().coerceAtLeast(1L)
            return when (expense.intervalUnit) {
                RecurrenceUnit.MONTHS -> {
                    val between = ChronoUnit.MONTHS.between(expense.startDate, today).coerceAtLeast(0L)
                    var k = (between / whole).coerceAtLeast(1L)
                    while (expense.startDate.plusMonths(whole * k).isBefore(today)) {
                        k++
                    }
                    expense.startDate.plusMonths(whole * k)
                }
                RecurrenceUnit.YEARS -> {
                    val between = ChronoUnit.YEARS.between(expense.startDate, today).coerceAtLeast(0L)
                    var k = (between / whole).coerceAtLeast(1L)
                    while (expense.startDate.plusYears(whole * k).isBefore(today)) {
                        k++
                    }
                    expense.startDate.plusYears(whole * k)
                }
                RecurrenceUnit.WEEKS -> {
                    val between = ChronoUnit.WEEKS.between(expense.startDate, today).coerceAtLeast(0L)
                    var k = (between / whole).coerceAtLeast(1L)
                    while (expense.startDate.plusWeeks(whole * k).isBefore(today)) {
                        k++
                    }
                    expense.startDate.plusWeeks(whole * k)
                }
                RecurrenceUnit.DAYS -> {
                    val between = ChronoUnit.DAYS.between(expense.startDate, today).coerceAtLeast(0L)
                    var k = (between / whole).coerceAtLeast(1L)
                    while (expense.startDate.plusDays(whole * k).isBefore(today)) {
                        k++
                    }
                    expense.startDate.plusDays(whole * k)
                }
            }
        }

        val cycleDays = when (expense.intervalUnit) {
            RecurrenceUnit.DAYS -> expense.intervalValue
            RecurrenceUnit.WEEKS -> expense.intervalValue.multiply(DAYS_PER_WEEK, HIGH_PRECISION)
            RecurrenceUnit.MONTHS -> expense.intervalValue.multiply(DAYS_PER_MONTH, HIGH_PRECISION)
            RecurrenceUnit.YEARS -> expense.intervalValue
                .multiply(MONTHS_PER_YEAR, HIGH_PRECISION)
                .multiply(DAYS_PER_MONTH, HIGH_PRECISION)
        }
        if (cycleDays < BigDecimal.ONE) {
            return today.plusDays(1L)
        }

        val daysBetween = ChronoUnit.DAYS.between(expense.startDate, today).coerceAtLeast(0L)
        var k = BigDecimal.valueOf(daysBetween)
            .divide(cycleDays, 0, RoundingMode.DOWN)
            .longValueExact()
            .coerceAtLeast(1L)

        fun dateForStep(step: Long): LocalDate {
            val offset = cycleDays
                .multiply(BigDecimal.valueOf(step), HIGH_PRECISION)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
                .coerceAtLeast(1L)
            return expense.startDate.plusDays(offset)
        }

        while (dateForStep(k).isBefore(today)) {
            k++
        }
        return dateForStep(k)
    }

    fun renewalInfo(expense: PeriodicExpense, today: LocalDate): RenewalInfo? {
        val nextDate = nextRenewalDate(expense, today) ?: return null
        val isFutureStart = expense.startDate.isAfter(today)
        val daysUntil = ChronoUnit.DAYS.between(today, nextDate).coerceAtLeast(0L)
        return RenewalInfo(
            nextDate = nextDate,
            daysUntil = daysUntil,
            isFutureStart = isFutureStart
        )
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
