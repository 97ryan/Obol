package app.obol.domain.math

import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.RecurrenceUnit
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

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
}
