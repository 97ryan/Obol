package app.obol.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.obol.domain.math.CurrencyCatalog
import app.obol.domain.model.AccentPalette
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.RecurringBillingMode
import app.obol.domain.model.ThemeMode
import app.obol.domain.model.UserPreferences
import app.obol.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.math.BigDecimal

private val Context.obolDataStore: DataStore<Preferences> by preferencesDataStore(name = "obol_preferences")

class UserPreferencesRepositoryImpl(
    private val context: Context
) : PreferencesRepository {

    private object Keys {
        val MONTHLY_BUDGET_CAP = stringPreferencesKey("monthly_budget_cap")
        val COMPLEXITY_MODE = stringPreferencesKey("complexity_mode")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val RECURRING_BILLING_MODE = stringPreferencesKey("recurring_billing_mode")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    override val userPreferences: Flow<UserPreferences> = context.obolDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val defaultCurrency = CurrencyCatalog.defaultForLocale().code
            val cap = prefs[Keys.MONTHLY_BUDGET_CAP]
                ?.let { runCatching { BigDecimal(it) }.getOrNull() }
                ?: BigDecimal("2500.00")
            val mode = prefs[Keys.COMPLEXITY_MODE]
                ?.let { runCatching { ComplexityMode.valueOf(it) }.getOrNull() }
                ?: ComplexityMode.SIMPLE
            val currencyCode = prefs[Keys.CURRENCY_CODE] ?: defaultCurrency
            val themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM
            val amoledBlack = prefs[Keys.AMOLED_BLACK] ?: false
            val accentPalette = prefs[Keys.ACCENT_PALETTE]
                ?.let { runCatching { AccentPalette.valueOf(it) }.getOrNull() }
                ?: AccentPalette.DYNAMIC
            val billingMode = prefs[Keys.RECURRING_BILLING_MODE]
                ?.let { runCatching { RecurringBillingMode.valueOf(it) }.getOrNull() }
                ?: RecurringBillingMode.BILLED_MONTHS_ONLY
            val completedOnboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: false

            UserPreferences(
                monthlyBudgetCap = cap,
                complexityMode = mode,
                currencyCode = currencyCode,
                themeMode = themeMode,
                amoledBlack = amoledBlack,
                accentPalette = accentPalette,
                recurringBillingMode = billingMode,
                hasCompletedOnboarding = completedOnboarding
            )
        }

    override suspend fun setMonthlyBudgetCap(cap: BigDecimal) {
        context.obolDataStore.edit { prefs ->
            prefs[Keys.MONTHLY_BUDGET_CAP] = cap.max(BigDecimal.ZERO).toPlainString()
        }
    }

    override suspend fun setComplexityMode(mode: ComplexityMode) {
        context.obolDataStore.edit { prefs ->
            prefs[Keys.COMPLEXITY_MODE] = mode.name
        }
    }

    override suspend fun setCurrencyCode(code: String) {
        context.obolDataStore.edit { prefs ->
            prefs[Keys.CURRENCY_CODE] = CurrencyCatalog.findByCode(code).code
        }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.obolDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    override suspend fun setAmoledBlack(enabled: Boolean) {
        context.obolDataStore.edit { prefs ->
            prefs[Keys.AMOLED_BLACK] = enabled
        }
    }

    override suspend fun setAccentPalette(palette: AccentPalette) {
        context.obolDataStore.edit { prefs ->
            prefs[Keys.ACCENT_PALETTE] = palette.name
        }
    }

    override suspend fun setRecurringBillingMode(mode: RecurringBillingMode) {
        context.obolDataStore.edit { prefs ->
            prefs[Keys.RECURRING_BILLING_MODE] = mode.name
        }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.obolDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    override suspend fun completeOnboarding(
        currencyCode: String,
        complexityMode: ComplexityMode,
        monthlyBudgetCap: BigDecimal
    ) {
        context.obolDataStore.edit { prefs ->
            prefs[Keys.CURRENCY_CODE] = CurrencyCatalog.findByCode(currencyCode).code
            prefs[Keys.COMPLEXITY_MODE] = complexityMode.name
            prefs[Keys.MONTHLY_BUDGET_CAP] = monthlyBudgetCap.max(BigDecimal.ZERO).toPlainString()
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }
}
