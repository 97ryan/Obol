package app.obol.ui.screens.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.domain.math.BudgetCalculator
import app.obol.domain.math.CurrencyCatalog
import app.obol.domain.model.Category
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.MonthlyBudgetSummary
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.Transaction
import app.obol.domain.model.UserPreferences
import app.obol.domain.repository.ObolRepository
import app.obol.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    val summary: MonthlyBudgetSummary? = null
)

class OverviewViewModel(
    private val repository: ObolRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<OverviewUiState> = combine(
        selectedMonth,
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
            currency = currency
        )
        val monthTxs = transactions
            .filter { YearMonth.from(it.date) == month }
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAtEpochMillis })

        OverviewUiState(
            selectedMonth = month,
            preferences = prefs,
            currency = currency,
            categories = categories,
            monthTransactions = monthTxs,
            summary = summary
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OverviewUiState()
    )

    fun previousMonth() {
        selectedMonth.update { it.minusMonths(1) }
    }

    fun nextMonth() {
        val currentMonth = YearMonth.now()
        selectedMonth.update { month ->
            if (month < currentMonth) month.plusMonths(1) else currentMonth
        }
    }

    fun resetToCurrentMonth() {
        selectedMonth.value = YearMonth.now()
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
}
