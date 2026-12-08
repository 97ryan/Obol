package app.obol.domain.math

import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.PeriodicMonthImpact
import app.obol.domain.model.RecurrenceUnit
import app.obol.domain.model.RecurringBillingMode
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

    fun isExactMonthlyCycle(expense: PeriodicExpense): Boolean {
        return expense.intervalUnit == RecurrenceUnit.MONTHS &&
            expense.intervalValue.compareTo(BigDecimal.ONE) == 0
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
     * Returns true when a periodic expense is active and has started on or before [month]
     * (or has no start date set).
     */
    fun isApplicableInMonth(expense: PeriodicExpense, month: YearMonth): Boolean {
        if (!expense.isActive) return false
        val start = expense.startDate ?: return true
        return !YearMonth.from(start).isAfter(month)
    }

    private fun cycleDaysForFractionalInterval(intervalValue: BigDecimal, unit: RecurrenceUnit): BigDecimal {
        return when (unit) {
            RecurrenceUnit.DAYS -> intervalValue
            RecurrenceUnit.WEEKS -> intervalValue.multiply(DAYS_PER_WEEK, HIGH_PRECISION)
            RecurrenceUnit.MONTHS -> intervalValue.multiply(DAYS_PER_MONTH, HIGH_PRECISION)
            RecurrenceUnit.YEARS -> intervalValue
                .multiply(MONTHS_PER_YEAR, HIGH_PRECISION)
                .multiply(DAYS_PER_MONTH, HIGH_PRECISION)
        }
    }

    private fun occurrenceForStep(
        startDate: LocalDate,
        intervalValue: BigDecimal,
        unit: RecurrenceUnit,
        step: Long
    ): LocalDate {
        if (step <= 0L) return startDate

        val normalized = intervalValue.stripTrailingZeros()
        if (normalized.scale() <= 0) {
            val whole = normalized.toBigInteger().toLong().coerceAtLeast(1L)
            return when (unit) {
                RecurrenceUnit.MONTHS -> startDate.plusMonths(whole * step)
                RecurrenceUnit.YEARS -> startDate.plusYears(whole * step)
                RecurrenceUnit.WEEKS -> startDate.plusWeeks(whole * step)
                RecurrenceUnit.DAYS -> startDate.plusDays(whole * step)
            }
        }

        val cycleDays = cycleDaysForFractionalInterval(intervalValue, unit)
        if (cycleDays < BigDecimal.ONE) {
            return startDate.plusDays(step)
        }
        val offset = cycleDays
            .multiply(BigDecimal.valueOf(step), HIGH_PRECISION)
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
            .coerceAtLeast(1L)
        return startDate.plusDays(offset)
    }

    private fun firstStepOnOrAfter(
        startDate: LocalDate,
        intervalValue: BigDecimal,
        unit: RecurrenceUnit,
        target: LocalDate,
        minStep: Long
    ): Long {
        val normalized = intervalValue.stripTrailingZeros()
        var k = if (normalized.scale() <= 0) {
            val whole = normalized.toBigInteger().toLong().coerceAtLeast(1L)
            val between = when (unit) {
                RecurrenceUnit.MONTHS -> ChronoUnit.MONTHS.between(startDate, target)
                RecurrenceUnit.YEARS -> ChronoUnit.YEARS.between(startDate, target)
                RecurrenceUnit.WEEKS -> ChronoUnit.WEEKS.between(startDate, target)
                RecurrenceUnit.DAYS -> ChronoUnit.DAYS.between(startDate, target)
            }.coerceAtLeast(0L)
            (between / whole).coerceAtLeast(minStep)
        } else {
            val cycleDays = cycleDaysForFractionalInterval(intervalValue, unit)
            if (cycleDays < BigDecimal.ONE) {
                ChronoUnit.DAYS.between(startDate, target).coerceAtLeast(minStep)
            } else {
                val daysBetween = ChronoUnit.DAYS.between(startDate, target).coerceAtLeast(0L)
                BigDecimal.valueOf(daysBetween)
                    .divide(cycleDays, 0, RoundingMode.DOWN)
                    .longValueExact()
                    .coerceAtLeast(minStep)
            }
        }

        while (occurrenceForStep(startDate, intervalValue, unit, k).isBefore(target)) {
            k++
        }
        return k
    }

    /**
     * Returns all concrete billing dates for [expense] that land inside [month],
     * or empty when [expense.startDate] is unset or invalid.
     */
    fun billingDatesInMonth(expense: PeriodicExpense, month: YearMonth): List<LocalDate> {
        val start = expense.startDate ?: return emptyList()
        if (expense.intervalValue <= BigDecimal.ZERO) return emptyList()

        val monthStart = month.atDay(1)
        val monthEnd = month.atEndOfMonth()
        if (start.isAfter(monthEnd)) return emptyList()

        val dates = mutableListOf<LocalDate>()
        var k = firstStepOnOrAfter(
            startDate = start,
            intervalValue = expense.intervalValue,
            unit = expense.intervalUnit,
            target = monthStart,
            minStep = 0L
        )
        while (true) {
            val date = occurrenceForStep(start, expense.intervalValue, expense.intervalUnit, k)
            if (date.isAfter(monthEnd)) break
            dates += date
            k++
        }
        return dates
    }

    /**
     * Returns the next [count] scheduled charge dates on or after [fromDate].
     */
    fun upcomingBillingDates(
        expense: PeriodicExpense,
        fromDate: LocalDate,
        count: Int = 2
    ): List<LocalDate> {
        val start = expense.startDate ?: return emptyList()
        if (expense.intervalValue <= BigDecimal.ZERO || count <= 0) return emptyList()

        val firstStep = if (start.isAfter(fromDate)) {
            0L
        } else {
            firstStepOnOrAfter(
                startDate = start,
                intervalValue = expense.intervalValue,
                unit = expense.intervalUnit,
                target = fromDate,
                minStep = 0L
            )
        }
        return (0 until count).map { offset ->
            occurrenceForStep(start, expense.intervalValue, expense.intervalUnit, firstStep + offset)
        }
    }

    /**
     * Computes the upcoming renewal date on or after [today] using exact whole calendar steps
     * for integer intervals and [DAYS_PER_MONTH] conversion for fractional intervals.
     * Returns null when no anchor/start date is set.
     */
    fun nextRenewalDate(expense: PeriodicExpense, today: LocalDate): LocalDate? {
        val start = expense.startDate ?: return null
        if (expense.intervalValue <= BigDecimal.ZERO) return null
        if (start.isAfter(today)) return start

        val k = firstStepOnOrAfter(
            startDate = start,
            intervalValue = expense.intervalValue,
            unit = expense.intervalUnit,
            target = today,
            minStep = 1L
        )
        return occurrenceForStep(start, expense.intervalValue, expense.intervalUnit, k)
    }

    fun renewalInfo(expense: PeriodicExpense, today: LocalDate): RenewalInfo? {
        val start = expense.startDate ?: return null
        val nextDate = nextRenewalDate(expense, today) ?: return null
        val isFutureStart = start.isAfter(today)
        val daysUntil = ChronoUnit.DAYS.between(today, nextDate).coerceAtLeast(0L)
        return RenewalInfo(
            nextDate = nextDate,
            daysUntil = daysUntil,
            isFutureStart = isFutureStart
        )
    }

    /**
     * Computes the budget impact of [expense] in [month] under [billingMode].
     *
     * In [RecurringBillingMode.BILLED_MONTHS_ONLY], undated non-monthly items automatically fall back
     * to smoothed monthly equivalents so they are never silently dropped.
     */
    fun monthlyImpact(
        expense: PeriodicExpense,
        month: YearMonth,
        billingMode: RecurringBillingMode,
        scale: Int = 2
    ): PeriodicMonthImpact? {
        if (!expense.isActive || expense.totalCost <= BigDecimal.ZERO || expense.intervalValue <= BigDecimal.ZERO) {
            return null
        }
        val start = expense.startDate
        if (start != null && YearMonth.from(start).isAfter(month)) {
            return null
        }

        if (billingMode == RecurringBillingMode.SPREAD_MONTHLY) {
            return PeriodicMonthImpact(
                expense = expense,
                amount = monthlyEquivalent(expense, scale),
                billingDates = emptyList(),
                isSmoothed = true,
                isUndatedFallback = false
            )
        }

        if (isExactMonthlyCycle(expense)) {
            val dates = if (start != null) billingDatesInMonth(expense, month) else emptyList()
            return PeriodicMonthImpact(
                expense = expense,
                amount = expense.totalCost.setScale(scale, RoundingMode.HALF_UP),
                billingDates = dates,
                isSmoothed = false,
                isUndatedFallback = false
            )
        }

        if (start == null) {
            return PeriodicMonthImpact(
                expense = expense,
                amount = monthlyEquivalent(expense, scale),
                billingDates = emptyList(),
                isSmoothed = true,
                isUndatedFallback = true
            )
        }

        val dates = billingDatesInMonth(expense, month)
        if (dates.isEmpty()) return null
        val total = expense.totalCost
            .multiply(BigDecimal(dates.size), HIGH_PRECISION)
            .setScale(scale, RoundingMode.HALF_UP)
        return PeriodicMonthImpact(
            expense = expense,
            amount = total,
            billingDates = dates,
            isSmoothed = false,
            isUndatedFallback = false
        )
    }

    fun monthlyImpacts(
        items: List<PeriodicExpense>,
        month: YearMonth,
        billingMode: RecurringBillingMode,
        scale: Int = 2
    ): List<PeriodicMonthImpact> {
        return items.mapNotNull { monthlyImpact(it, month, billingMode, scale) }
    }

    fun totalMonthlyImpact(impacts: List<PeriodicMonthImpact>, scale: Int = 2): BigDecimal {
        val zero = BigDecimal.ZERO.setScale(scale, RoundingMode.HALF_UP)
        return impacts.fold(zero) { acc, impact ->
            acc.add(impact.amount.setScale(scale, RoundingMode.HALF_UP))
        }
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
