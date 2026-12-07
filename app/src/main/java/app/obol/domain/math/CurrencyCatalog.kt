package app.obol.domain.math

import app.obol.domain.model.CurrencySpec
import java.util.Currency
import java.util.Locale

object CurrencyCatalog {
    val currencies: List<CurrencySpec> = listOf(
        CurrencySpec("USD", "$", "US Dollar", 2),
        CurrencySpec("CAD", "CA$", "Canadian Dollar", 2),
        CurrencySpec("EUR", "€", "Euro", 2),
        CurrencySpec("GBP", "£", "British Pound", 2),
        CurrencySpec("JPY", "¥", "Japanese Yen", 0),
        CurrencySpec("AUD", "A$", "Australian Dollar", 2),
        CurrencySpec("NZD", "NZ$", "New Zealand Dollar", 2),
        CurrencySpec("CHF", "CHF ", "Swiss Franc", 2),
        CurrencySpec("SEK", "kr ", "Swedish Krona", 2),
        CurrencySpec("NOK", "kr ", "Norwegian Krone", 2),
        CurrencySpec("DKK", "kr ", "Danish Krone", 2),
        CurrencySpec("PLN", "zł ", "Polish Zloty", 2),
        CurrencySpec("CZK", "Kč ", "Czech Koruna", 2),
        CurrencySpec("INR", "₹", "Indian Rupee", 2),
        CurrencySpec("BRL", "R$", "Brazilian Real", 2),
        CurrencySpec("MXN", "MX$", "Mexican Peso", 2),
        CurrencySpec("KRW", "₩", "South Korean Won", 0),
        CurrencySpec("SGD", "S$", "Singapore Dollar", 2),
        CurrencySpec("HKD", "HK$", "Hong Kong Dollar", 2),
        CurrencySpec("ZAR", "R ", "South African Rand", 2),
        CurrencySpec("TRY", "₺", "Turkish Lira", 2),
        CurrencySpec("KWD", "KD ", "Kuwaiti Dinar", 3)
    )

    private val byCode: Map<String, CurrencySpec> = currencies.associateBy { it.code }

    fun findByCode(code: String): CurrencySpec {
        return byCode[code.uppercase(Locale.ROOT)] ?: currencies.first()
    }

    fun defaultForLocale(locale: Locale = Locale.getDefault()): CurrencySpec {
        return runCatching {
            val iso = Currency.getInstance(locale).currencyCode
            byCode[iso]
        }.getOrNull() ?: currencies.first()
    }
}
