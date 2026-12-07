package app.obol.domain.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class CurrencyFormatterTest {

    @Test
    fun `formats USD positive, negative, and plus sign accurately`() {
        val usd = CurrencyCatalog.findByCode("USD")
        assertEquals("$1,234.56", CurrencyFormatter.format(BigDecimal("1234.56"), usd, locale = Locale.US))
        assertEquals("-$14.29", CurrencyFormatter.format(BigDecimal("-14.29"), usd, locale = Locale.US))
        assertEquals("+$250.00", CurrencyFormatter.format(BigDecimal("250"), usd, showPlusSign = true, locale = Locale.US))
    }

    @Test
    fun `formats JPY with zero decimal places and KWD with three`() {
        val jpy = CurrencyCatalog.findByCode("JPY")
        val kwd = CurrencyCatalog.findByCode("KWD")
        assertEquals("¥1,500", CurrencyFormatter.format(BigDecimal("1500.4"), jpy, locale = Locale.US))
        assertEquals("KD 12.500", CurrencyFormatter.format(BigDecimal("12.5"), kwd, locale = Locale.US))
    }

    @Test
    fun `formats compact numbers without trailing decimal zeroes`() {
        assertEquals("3.5", CurrencyFormatter.formatCompactNumber(BigDecimal("3.50")))
        assertEquals("6", CurrencyFormatter.formatCompactNumber(BigDecimal("6.00")))
    }

    @Test
    fun `parses valid decimal inputs and rejects negative or malformed strings`() {
        assertEquals(BigDecimal("1250.75"), CurrencyFormatter.parseDecimalInput("$1,250.75", Locale.US))
        assertEquals(BigDecimal("3.5"), CurrencyFormatter.parseDecimalInput(" 3.5 ", Locale.US))
        assertNull(CurrencyFormatter.parseDecimalInput("-10", Locale.US))
        assertNull(CurrencyFormatter.parseDecimalInput("abc", Locale.US))
        assertNull(CurrencyFormatter.parseDecimalInput("", Locale.US))
    }
}
