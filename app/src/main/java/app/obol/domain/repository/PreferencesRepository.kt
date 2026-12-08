package app.obol.domain.repository

import app.obol.domain.model.AccentPalette
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.RecurringBillingMode
import app.obol.domain.model.ThemeMode
import app.obol.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

interface PreferencesRepository {
    val userPreferences: Flow<UserPreferences>

    suspend fun setMonthlyBudgetCap(cap: BigDecimal)
    suspend fun setComplexityMode(mode: ComplexityMode)
    suspend fun setCurrencyCode(code: String)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setAmoledBlack(enabled: Boolean)
    suspend fun setAccentPalette(palette: AccentPalette)
    suspend fun setRecurringBillingMode(mode: RecurringBillingMode)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun completeOnboarding(
        currencyCode: String,
        complexityMode: ComplexityMode,
        monthlyBudgetCap: BigDecimal
    )
}
