package app.obol.domain.math

import app.obol.domain.model.CurrencySpec
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale

object CurrencyFormatter {

    /**
     * Formats [amount] using [BigDecimal] precision (never Float/Double) and [currency] fraction digits.
     */
    fun format(
        amount: BigDecimal,
        currency: CurrencySpec,
        showPlusSign: Boolean = false,
        locale: Locale = Locale.getDefault()
    ): String {
        val scaled = amount.setScale(currency.fractionDigits, RoundingMode.HALF_UP)
        val isNegative = scaled.signum() < 0
        val isPositive = scaled.signum() > 0
        val absValue = scaled.abs()

        val numberFormatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = currency.fractionDigits
            maximumFractionDigits = currency.fractionDigits
            roundingMode = RoundingMode.HALF_UP
            isGroupingUsed = true
        }
        val formattedDigits = numberFormatter.format(absValue)

        val signPrefix = when {
            isNegative -> "-"
            isPositive && showPlusSign -> "+"
            else -> ""
        }
        return "$signPrefix${currency.symbol}$formattedDigits"
    }

    /**
     * Formats non-currency numeric values like recurrence intervals (e.g. "3.5" instead of "3.50").
     */
    fun formatCompactNumber(value: BigDecimal, maxDecimals: Int = 2): String {
        val rounded = value.setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros()
        return if (rounded.compareTo(BigDecimal.ZERO) == 0) "0" else rounded.toPlainString()
    }

    /**
     * Parses user-entered decimal text cleanly into a non-negative [BigDecimal], or null if invalid.
     */
    fun parseDecimalInput(
        raw: String,
        locale: Locale = Locale.getDefault()
    ): BigDecimal? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val symbols = DecimalFormatSymbols.getInstance(locale)
        val localeDecimal = symbols.decimalSeparator
        val localeGrouping = symbols.groupingSeparator

        // Keep only digits, '.', ',', and '-'
        val cleaned = buildString {
            for (ch in trimmed) {
                when {
                    ch.isDigit() || ch == '.' || ch == ',' || ch == '-' -> append(ch)
                    ch.isWhitespace() || ch == '\u00A0' -> Unit
                    // Ignore currency symbols/letters in pasted strings like "$1,250.00"
                }
            }
        }
        if (cleaned.isEmpty() || cleaned == "-" || cleaned == "." || cleaned == ",") return null
        if (cleaned.startsWith("-")) return null

        val normalized = when {
            cleaned.contains('.') && cleaned.contains(',') -> {
                // Both separators present: treat the rightmost separator as decimal, strip the other
                val lastDot = cleaned.lastIndexOf('.')
                val lastComma = cleaned.lastIndexOf(',')
                if (lastDot > lastComma) {
                    cleaned.replace(",", "")
                } else {
                    cleaned.replace(".", "").replace(',', '.')
                }
            }
            cleaned.contains(',') -> {
                val commaCount = cleaned.count { it == ',' }
                if (commaCount > 1) {
                    cleaned.replace(",", "")
                } else if (localeDecimal == ',') {
                    cleaned.replace(',', '.')
                } else {
                    // Single comma in dot-decimal locale: treat as decimal only if not 3-digit grouping
                    val afterComma = cleaned.substringAfter(',')
                    val beforeComma = cleaned.substringBefore(',')
                    if (localeGrouping == ',' && afterComma.length == 3 && beforeComma.isNotEmpty()) {
                        cleaned.replace(",", "")
                    } else {
                        cleaned.replace(',', '.')
                    }
                }
            }
            else -> cleaned
        }

        return runCatching {
            val parsed = BigDecimal(normalized)
            if (parsed.signum() < 0) null else parsed
        }.getOrNull()
    }
}
