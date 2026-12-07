package app.obol.domain.math

import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.RecurrenceUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class AmortizationCalculatorTest {

    @Test
    fun `supplements 50 over 3_5 months yields 14_29 per month`() {
        val result = AmortizationCalculator.monthlyEquivalent(
            totalCost = BigDecimal("50"),
            intervalValue = BigDecimal("3.5"),
            unit = RecurrenceUnit.MONTHS,
            scale = 2
        )
        assertEquals(BigDecimal("14.29"), result)
    }

    @Test
    fun `car service 120 over 6 months yields 20_00 per month`() {
        val result = AmortizationCalculator.monthlyEquivalent(
            totalCost = BigDecimal("120"),
            intervalValue = BigDecimal("6"),
            unit = RecurrenceUnit.MONTHS,
            scale = 2
        )
        assertEquals(BigDecimal("20.00"), result)
    }

    @Test
    fun `days unit converts using 30_4375 days per month`() {
        val months = AmortizationCalculator.intervalToMonths(
            intervalValue = BigDecimal("30.4375"),
            unit = RecurrenceUnit.DAYS
        )
        assertEquals(0, months.compareTo(BigDecimal.ONE))

        val monthlyCost = AmortizationCalculator.monthlyEquivalent(
            totalCost = BigDecimal("60.00"),
            intervalValue = BigDecimal("30.4375"),
            unit = RecurrenceUnit.DAYS,
            scale = 2
        )
        assertEquals(BigDecimal("60.00"), monthlyCost)
    }

    @Test
    fun `weeks unit converts via 7 days per week and 30_4375 days per month`() {
        // 4 weeks = 28 days -> 28 / 30.4375 = 0.919917864476386... months
        // 100 / 0.919917864476386... = 108.705357... -> 108.71
        val monthlyCost = AmortizationCalculator.monthlyEquivalent(
            totalCost = BigDecimal("100"),
            intervalValue = BigDecimal("4"),
            unit = RecurrenceUnit.WEEKS,
            scale = 2
        )
        assertEquals(BigDecimal("108.71"), monthlyCost)
    }

    @Test
    fun `years unit multiplies by 12 months`() {
        val monthlyCost = AmortizationCalculator.monthlyEquivalent(
            totalCost = BigDecimal("240"),
            intervalValue = BigDecimal("2"),
            unit = RecurrenceUnit.YEARS,
            scale = 2
        )
        assertEquals(BigDecimal("10.00"), monthlyCost)
    }

    @Test
    fun `zero decimal scale currencies such as JPY round cleanly`() {
        val monthlyCost = AmortizationCalculator.monthlyEquivalent(
            totalCost = BigDecimal("5000"),
            intervalValue = BigDecimal("3.5"),
            unit = RecurrenceUnit.MONTHS,
            scale = 0
        )
        assertEquals(BigDecimal("1429"), monthlyCost)
    }

    @Test
    fun `totalMonthlyAmortized sums only active items using rounded equivalents`() {
        val items = listOf(
            PeriodicExpense(
                id = 1L,
                name = "Supplements",
                totalCost = BigDecimal("50"),
                intervalValue = BigDecimal("3.5"),
                intervalUnit = RecurrenceUnit.MONTHS,
                startDate = LocalDate.of(2026, 1, 1),
                isActive = true
            ),
            PeriodicExpense(
                id = 2L,
                name = "Car service",
                totalCost = BigDecimal("120"),
                intervalValue = BigDecimal("6"),
                intervalUnit = RecurrenceUnit.MONTHS,
                startDate = LocalDate.of(2026, 1, 1),
                isActive = true
            ),
            PeriodicExpense(
                id = 3L,
                name = "Paused gym annual",
                totalCost = BigDecimal("600"),
                intervalValue = BigDecimal("12"),
                intervalUnit = RecurrenceUnit.MONTHS,
                startDate = LocalDate.of(2026, 1, 1),
                isActive = false
            )
        )
        val total = AmortizationCalculator.totalMonthlyAmortized(items, scale = 2)
        assertEquals(BigDecimal("34.29"), total)
    }

    @Test
    fun `invalid zero or negative inputs safely return scaled zero`() {
        assertEquals(
            BigDecimal("0.00"),
            AmortizationCalculator.monthlyEquivalent(BigDecimal("50"), BigDecimal.ZERO, RecurrenceUnit.MONTHS, 2)
        )
        assertEquals(
            BigDecimal("0.00"),
            AmortizationCalculator.monthlyEquivalent(BigDecimal("-10"), BigDecimal("2"), RecurrenceUnit.MONTHS, 2)
        )
    }

    @Test
    fun `isApplicableInMonth checks active flag and startDate month`() {
        val item = PeriodicExpense(
            id = 1L,
            name = "Streaming",
            totalCost = BigDecimal("15.00"),
            intervalValue = BigDecimal("1"),
            intervalUnit = RecurrenceUnit.MONTHS,
            startDate = LocalDate.of(2026, 6, 15),
            isActive = true
        )

        assertFalse(AmortizationCalculator.isApplicableInMonth(item, YearMonth.of(2026, 5)))
        assertTrue(AmortizationCalculator.isApplicableInMonth(item, YearMonth.of(2026, 6)))
        assertTrue(AmortizationCalculator.isApplicableInMonth(item, YearMonth.of(2026, 7)))
        assertFalse(AmortizationCalculator.isApplicableInMonth(item.copy(isActive = false), YearMonth.of(2026, 7)))
    }

    @Test
    fun `nextRenewalDate handles same day, exact due today, fractional months, weeks, days, years, and future start`() {
        val today = LocalDate.of(2026, 6, 15)

        // Anchor equals today -> advances by 1 cycle rather than claiming due today immediately
        val monthlySameDay = PeriodicExpense(
            name = "Internet",
            totalCost = BigDecimal("70"),
            intervalValue = BigDecimal("1"),
            intervalUnit = RecurrenceUnit.MONTHS,
            startDate = today
        )
        val monthlySameDayInfo = AmortizationCalculator.renewalInfo(monthlySameDay, today)
        assertNotNull(monthlySameDayInfo)
        assertEquals(LocalDate.of(2026, 7, 15), monthlySameDayInfo!!.nextDate)
        assertEquals(30L, monthlySameDayInfo.daysUntil)
        assertFalse(monthlySameDayInfo.isFutureStart)

        // Anchor 3 months earlier hits today exactly -> daysUntil == 0
        val quarterlyDueToday = PeriodicExpense(
            name = "Water filter",
            totalCost = BigDecimal("45"),
            intervalValue = BigDecimal("3"),
            intervalUnit = RecurrenceUnit.MONTHS,
            startDate = LocalDate.of(2026, 3, 15)
        )
        val dueTodayInfo = AmortizationCalculator.renewalInfo(quarterlyDueToday, today)
        assertNotNull(dueTodayInfo)
        assertEquals(today, dueTodayInfo!!.nextDate)
        assertEquals(0L, dueTodayInfo.daysUntil)

        // Fractional months (3.5 months = ~107 days from Jan 1 -> ~Apr 17 -> ~Aug 2)
        val fractional = PeriodicExpense(
            name = "Supplements",
            totalCost = BigDecimal("50"),
            intervalValue = BigDecimal("3.5"),
            intervalUnit = RecurrenceUnit.MONTHS,
            startDate = LocalDate.of(2026, 1, 1)
        )
        val fractionalNext = AmortizationCalculator.nextRenewalDate(fractional, today)
        assertEquals(LocalDate.of(2026, 8, 2), fractionalNext)

        // Weeks, days, years
        val biweekly = PeriodicExpense(
            name = "Produce box",
            totalCost = BigDecimal("30"),
            intervalValue = BigDecimal("2"),
            intervalUnit = RecurrenceUnit.WEEKS,
            startDate = LocalDate.of(2026, 6, 1)
        )
        assertEquals(LocalDate.of(2026, 6, 15), AmortizationCalculator.nextRenewalDate(biweekly, today))

        val everyTenDays = PeriodicExpense(
            name = "Dog treats",
            totalCost = BigDecimal("20"),
            intervalValue = BigDecimal("10"),
            intervalUnit = RecurrenceUnit.DAYS,
            startDate = LocalDate.of(2026, 6, 1)
        )
        assertEquals(LocalDate.of(2026, 6, 21), AmortizationCalculator.nextRenewalDate(everyTenDays, today))

        val annual = PeriodicExpense(
            name = "Domain",
            totalCost = BigDecimal("15"),
            intervalValue = BigDecimal("1"),
            intervalUnit = RecurrenceUnit.YEARS,
            startDate = LocalDate.of(2024, 6, 10)
        )
        assertEquals(LocalDate.of(2027, 6, 10), AmortizationCalculator.nextRenewalDate(annual, today))

        // Future start date
        val futureStart = monthlySameDay.copy(startDate = LocalDate.of(2026, 7, 1))
        val futureInfo = AmortizationCalculator.renewalInfo(futureStart, today)
        assertNotNull(futureInfo)
        assertTrue(futureInfo!!.isFutureStart)
        assertEquals(LocalDate.of(2026, 7, 1), futureInfo.nextDate)
        assertEquals(16L, futureInfo.daysUntil)

        // Invalid interval
        assertNull(AmortizationCalculator.nextRenewalDate(monthlySameDay.copy(intervalValue = BigDecimal.ZERO), today))
    }
}
