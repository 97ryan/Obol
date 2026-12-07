package app.obol.ui.screens.periodic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.domain.math.AmortizationCalculator
import app.obol.domain.math.CurrencyCatalog
import app.obol.domain.model.Category
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.RenewalInfo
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
import java.time.LocalDate

data class PeriodicUiState(
    val preferences: UserPreferences = UserPreferences(),
    val currency: CurrencySpec = CurrencyCatalog.findByCode("USD"),
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val filterUncategorizedOnly: Boolean = false,
    val isCategoryFiltered: Boolean = false,
    val activeFilterLabel: String? = null,
    val hasAnyItems: Boolean = false,
    val activeItems: List<PeriodicExpense> = emptyList(),
    val pausedItems: List<PeriodicExpense> = emptyList(),
    val renewalById: Map<Long, RenewalInfo> = emptyMap(),
    val totalMonthlyAmortized: BigDecimal = BigDecimal.ZERO,
    val totalAnnualized: BigDecimal = BigDecimal.ZERO
)

class PeriodicViewModel(
    private val repository: ObolRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val selectedCategoryId = MutableStateFlow<Long?>(null)
    private val filterUncategorizedOnly = MutableStateFlow(false)

    val uiState: StateFlow<PeriodicUiState> = combine(
        preferencesRepository.userPreferences,
        repository.observeCategories(),
        repository.observePeriodicExpenses(),
        selectedCategoryId,
        filterUncategorizedOnly
    ) { prefs, categories, items, selectedCatId, uncategorizedOnly ->
        val currency = CurrencyCatalog.findByCode(prefs.currencyCode)
        val catMap = categories.associateBy { it.id }
        val detailed = prefs.complexityMode == ComplexityMode.DETAILED

        val effectiveUncategorized = detailed && uncategorizedOnly
        val effectiveCatId = if (detailed && !effectiveUncategorized && selectedCatId != null && catMap.containsKey(selectedCatId)) {
            selectedCatId
        } else {
            null
        }
        val isFiltered = effectiveUncategorized || effectiveCatId != null
        val filterLabel = when {
            effectiveUncategorized -> "Uncategorized"
            effectiveCatId != null -> catMap[effectiveCatId]?.name
            else -> null
        }

        val filteredItems = items.filter { item ->
            when {
                effectiveUncategorized -> item.categoryId == null || !catMap.containsKey(item.categoryId)
                effectiveCatId != null -> item.categoryId == effectiveCatId
                else -> true
            }
        }

        val itemComparator = compareByDescending<PeriodicExpense> {
            AmortizationCalculator.monthlyEquivalent(it, currency.fractionDigits)
        }.thenBy { it.name.lowercase() }

        val active = filteredItems.filter { it.isActive }.sortedWith(itemComparator)
        val paused = filteredItems.filter { !it.isActive }.sortedWith(itemComparator)
        val monthly = AmortizationCalculator.totalMonthlyAmortized(active, currency.fractionDigits)
        val annual = AmortizationCalculator.annualEquivalent(monthly, currency.fractionDigits)

        val today = LocalDate.now()
        val renewalById = active.mapNotNull { item ->
            AmortizationCalculator.renewalInfo(item, today)?.let { info -> item.id to info }
        }.toMap()

        PeriodicUiState(
            preferences = prefs,
            currency = currency,
            categories = categories,
            selectedCategoryId = effectiveCatId,
            filterUncategorizedOnly = effectiveUncategorized,
            isCategoryFiltered = isFiltered,
            activeFilterLabel = filterLabel,
            hasAnyItems = items.isNotEmpty(),
            activeItems = active,
            pausedItems = paused,
            renewalById = renewalById,
            totalMonthlyAmortized = monthly,
            totalAnnualized = annual
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PeriodicUiState()
    )

    fun selectAllCategories() {
        selectedCategoryId.value = null
        filterUncategorizedOnly.value = false
    }

    fun selectUncategorizedFilter() {
        selectedCategoryId.value = null
        filterUncategorizedOnly.value = true
    }

    fun selectCategoryFilter(categoryId: Long) {
        filterUncategorizedOnly.value = false
        selectedCategoryId.value = if (selectedCategoryId.value == categoryId) null else categoryId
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

    fun restorePeriodicExpense(expense: PeriodicExpense) {
        viewModelScope.launch {
            repository.savePeriodicExpense(expense.copy(id = 0L))
        }
    }
}
