package app.obol.ui.screens.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.di.SelectedMonthStore
import app.obol.domain.math.AmortizationCalculator
import app.obol.domain.math.BudgetCalculator
import app.obol.domain.math.CurrencyCatalog
import app.obol.domain.model.Category
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.MonthlyBudgetSummary
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.PeriodicMonthImpact
import app.obol.domain.model.Transaction
import app.obol.domain.model.UserPreferences
import app.obol.domain.repository.ObolRepository
import app.obol.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

data class OverviewUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val preferences: UserPreferences = UserPreferences(),
    val currency: CurrencySpec = CurrencyCatalog.findByCode("USD"),
    val categories: List<Category> = emptyList(),
    val monthTransactions: List<Transaction> = emptyList(),
    val monthPeriodicImpacts: List<PeriodicMonthImpact> = emptyList(),
    val summary: MonthlyBudgetSummary? = null
)

class OverviewViewModel(
    private val repository: ObolRepository,
    private val preferencesRepository: PreferencesRepository,
    private val selectedMonthStore: SelectedMonthStore
) : ViewModel() {

    val uiState: StateFlow<OverviewUiState> = combine(
        selectedMonthStore.selectedMonth,
        preferencesRepository.userPreferences,
        repository.observeCategories(),
        repository.observeTransactions(),
        repository.observePeriodicExpenses()
    ) { month, prefs, categories, transactions, periodics ->
        val currency = CurrencyCatalog.findByCode(prefs.currencyCode)
        val summary = BudgetCalculator.calculateMonthlySummary(
            month = month,
            today = LocalDate.now(),
            budgetCap = prefs.monthlyBudgetCap,
            transactions = transactions,
            periodicExpenses = periodics,
            categories = categories,
            currency = currency,
            recurringBillingMode = prefs.recurringBillingMode
        )
        val monthTxs = transactions
            .filter { YearMonth.from(it.date) == month }
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAtEpochMillis })
        val monthImpacts = AmortizationCalculator.monthlyImpacts(
            items = periodics,
            month = month,
            billingMode = prefs.recurringBillingMode,
            scale = currency.fractionDigits
        ).sortedWith(
            compareByDescending<PeriodicMonthImpact> { it.amount }
                .thenBy { it.expense.name.lowercase() }
        )

        OverviewUiState(
            selectedMonth = month,
            preferences = prefs,
            currency = currency,
            categories = categories,
            monthTransactions = monthTxs,
            monthPeriodicImpacts = monthImpacts,
            summary = summary
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OverviewUiState()
    )

    fun previousMonth() {
        selectedMonthStore.previousMonth()
    }

    fun nextMonth() {
        selectedMonthStore.nextMonth()
    }

    fun resetToCurrentMonth() {
        selectedMonthStore.resetToCurrentMonth()
    }

    fun toggleComplexityMode() {
        val current = uiState.value.preferences.complexityMode
        val next = if (current == ComplexityMode.SIMPLE) ComplexityMode.DETAILED else ComplexityMode.SIMPLE
        viewModelScope.launch {
            preferencesRepository.setComplexityMode(next)
        }
    }

    fun updateBudgetCap(cap: BigDecimal) {
        viewModelScope.launch {
            preferencesRepository.setMonthlyBudgetCap(cap)
        }
    }

    fun saveTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.saveTransaction(transaction)
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction.id)
        }
    }

    fun restoreTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.saveTransaction(transaction.copy(id = 0L))
        }
    }

    fun savePeriodicExpense(expense: PeriodicExpense) {
        viewModelScope.launch {
            repository.savePeriodicExpense(expense)
        }
    }

    fun deletePeriodicExpense(expense: PeriodicExpense) {
        viewModelScope.launch {
            repository.deletePeriodicExpense(expense.id)
        }
    }

    fun restorePeriodicExpense(expense: PeriodicExpense) {
        viewModelScope.launch {
            repository.savePeriodicExpense(expense.copy(id = 0L))
        }
    }
}
