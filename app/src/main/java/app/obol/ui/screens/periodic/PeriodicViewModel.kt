package app.obol.ui.screens.periodic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.domain.math.AmortizationCalculator
import app.obol.domain.math.CurrencyCatalog
import app.obol.domain.model.Category
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.UserPreferences
import app.obol.domain.repository.ObolRepository
import app.obol.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class PeriodicUiState(
    val preferences: UserPreferences = UserPreferences(),
    val currency: CurrencySpec = CurrencyCatalog.findByCode("USD"),
    val categories: List<Category> = emptyList(),
    val activeItems: List<PeriodicExpense> = emptyList(),
    val pausedItems: List<PeriodicExpense> = emptyList(),
    val totalMonthlyAmortized: BigDecimal = BigDecimal.ZERO,
    val totalAnnualized: BigDecimal = BigDecimal.ZERO
)

class PeriodicViewModel(
    private val repository: ObolRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<PeriodicUiState> = combine(
        preferencesRepository.userPreferences,
        repository.observeCategories(),
        repository.observePeriodicExpenses()
    ) { prefs, categories, items ->
        val currency = CurrencyCatalog.findByCode(prefs.currencyCode)
        val active = items.filter { it.isActive }
        val paused = items.filter { !it.isActive }
        val monthly = AmortizationCalculator.totalMonthlyAmortized(active, currency.fractionDigits)
        val annual = AmortizationCalculator.annualEquivalent(monthly, currency.fractionDigits)

        PeriodicUiState(
            preferences = prefs,
            currency = currency,
            categories = categories,
            activeItems = active,
            pausedItems = paused,
            totalMonthlyAmortized = monthly,
            totalAnnualized = annual
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PeriodicUiState()
    )

    fun savePeriodicExpense(expense: PeriodicExpense) {
        viewModelScope.launch {
            repository.savePeriodicExpense(expense)
        }
    }

    fun toggleActive(expense: PeriodicExpense, active: Boolean) {
        viewModelScope.launch {
            repository.setPeriodicExpenseActive(expense.id, active)
        }
    }

    fun deletePeriodicExpense(expense: PeriodicExpense) {
        viewModelScope.launch {
            repository.deletePeriodicExpense(expense.id)
        }
    }
}
