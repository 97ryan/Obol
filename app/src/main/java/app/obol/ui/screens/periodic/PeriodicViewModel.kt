package app.obol.ui.screens.periodic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.domain.math.AmortizationCalculator
import app.obol.domain.math.CurrencyCatalog
import app.obol.domain.model.Category
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.PeriodicKind
import app.obol.domain.model.UserPreferences
import app.obol.domain.repository.ObolRepository
import app.obol.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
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
    val selectedTab: PeriodicKind = PeriodicKind.PERIODIC,
    val periodicActiveItems: List<PeriodicExpense> = emptyList(),
    val periodicPausedItems: List<PeriodicExpense> = emptyList(),
    val periodicMonthlyTotal: BigDecimal = BigDecimal.ZERO,
    val subscriptionActiveItems: List<PeriodicExpense> = emptyList(),
    val subscriptionPausedItems: List<PeriodicExpense> = emptyList(),
    val subscriptionMonthlyTotal: BigDecimal = BigDecimal.ZERO,
    val totalMonthlyRecurring: BigDecimal = BigDecimal.ZERO,
    val totalAnnualized: BigDecimal = BigDecimal.ZERO
)

class PeriodicViewModel(
    private val repository: ObolRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(PeriodicKind.PERIODIC)

    val uiState: StateFlow<PeriodicUiState> = combine(
        selectedTab,
        preferencesRepository.userPreferences,
        repository.observeCategories(),
        repository.observePeriodicExpenses()
    ) { tab, prefs, categories, items ->
        val currency = CurrencyCatalog.findByCode(prefs.currencyCode)

        val periodicItems = items.filter { it.kind == PeriodicKind.PERIODIC }
        val subscriptionItems = items.filter { it.kind == PeriodicKind.SUBSCRIPTION }

        val periodicActive = periodicItems.filter { it.isActive }
        val periodicPaused = periodicItems.filter { !it.isActive }
        val subscriptionActive = subscriptionItems.filter { it.isActive }
        val subscriptionPaused = subscriptionItems.filter { !it.isActive }

        val periodicMonthly = AmortizationCalculator.totalMonthlyAmortized(periodicActive, currency.fractionDigits)
        val subscriptionMonthly = AmortizationCalculator.totalMonthlyAmortized(subscriptionActive, currency.fractionDigits)
        val totalMonthly = periodicMonthly.add(subscriptionMonthly)
        val annual = AmortizationCalculator.annualEquivalent(totalMonthly, currency.fractionDigits)

        PeriodicUiState(
            preferences = prefs,
            currency = currency,
            categories = categories,
            selectedTab = tab,
            periodicActiveItems = periodicActive,
            periodicPausedItems = periodicPaused,
            periodicMonthlyTotal = periodicMonthly,
            subscriptionActiveItems = subscriptionActive,
            subscriptionPausedItems = subscriptionPaused,
            subscriptionMonthlyTotal = subscriptionMonthly,
            totalMonthlyRecurring = totalMonthly,
            totalAnnualized = annual
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PeriodicUiState()
    )

    fun selectTab(kind: PeriodicKind) {
        selectedTab.value = kind
    }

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
