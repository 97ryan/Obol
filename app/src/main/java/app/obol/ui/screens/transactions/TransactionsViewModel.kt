package app.obol.ui.screens.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.domain.math.CurrencyCatalog
import app.obol.domain.model.Category
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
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
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

enum class LedgerTypeFilter {
    ALL,
    EXPENSES,
    INCOME
}

data class DayTransactionGroup(
    val date: LocalDate,
    val netAmount: BigDecimal,
    val transactions: List<Transaction>
)

data class TransactionsUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val searchQuery: String = "",
    val typeFilter: LedgerTypeFilter = LedgerTypeFilter.ALL,
    val selectedCategoryId: Long? = null,
    val filterUncategorizedOnly: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val currency: CurrencySpec = CurrencyCatalog.findByCode("USD"),
    val categories: List<Category> = emptyList(),
    val dayGroups: List<DayTransactionGroup> = emptyList()
)

class TransactionsViewModel(
    private val repository: ObolRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val searchQuery = MutableStateFlow("")
    private val typeFilter = MutableStateFlow(LedgerTypeFilter.ALL)
    private val selectedCategoryId = MutableStateFlow<Long?>(null)
    private val filterUncategorizedOnly = MutableStateFlow(false)

    private val filterState = combine(
        selectedMonth,
        searchQuery,
        typeFilter,
        selectedCategoryId,
        filterUncategorizedOnly
    ) { month, query, type, catId, uncategorizedOnly ->
        FilterParams(month, query, type, catId, uncategorizedOnly)
    }

    val uiState: StateFlow<TransactionsUiState> = combine(
        filterState,
        preferencesRepository.userPreferences,
        repository.observeCategories(),
        repository.observeTransactions()
    ) { filters, prefs, categories, transactions ->
        val currency = CurrencyCatalog.findByCode(prefs.currencyCode)
        val catMap = categories.associateBy { it.id }
        val q = filters.query.trim().lowercase()

        val filtered = transactions.asSequence()
            .filter { YearMonth.from(it.date) == filters.month }
            .filter { tx ->
                when (filters.type) {
                    LedgerTypeFilter.ALL -> true
                    LedgerTypeFilter.EXPENSES -> tx.type == TransactionType.EXPENSE
                    LedgerTypeFilter.INCOME -> tx.type == TransactionType.INCOME
                }
            }
            .filter { tx ->
                if (prefs.complexityMode != ComplexityMode.DETAILED) {
                    true
                } else if (filters.uncategorizedOnly) {
                    tx.categoryId == null || !catMap.containsKey(tx.categoryId)
                } else if (filters.categoryId != null) {
                    tx.categoryId == filters.categoryId
                } else {
                    true
                }
            }
            .filter { tx ->
                if (q.isEmpty()) {
                    true
                } else {
                    val catName = tx.categoryId?.let { catMap[it]?.name } ?: "Uncategorized"
                    tx.note.lowercase().contains(q) ||
                        catName.lowercase().contains(q) ||
                        tx.amount.toPlainString().contains(q)
                }
            }
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAtEpochMillis })
            .toList()

        val zero = BigDecimal.ZERO.setScale(currency.fractionDigits, RoundingMode.HALF_UP)
        val groups = filtered
            .groupBy { it.date }
            .entries
            .sortedByDescending { it.key }
            .map { (date, txs) ->
                val net = txs.fold(zero) { acc, tx ->
                    val signed = if (tx.type == TransactionType.INCOME) tx.amount else tx.amount.negate()
                    acc.add(signed.setScale(currency.fractionDigits, RoundingMode.HALF_UP))
                }
                DayTransactionGroup(date = date, netAmount = net, transactions = txs)
            }

        TransactionsUiState(
            selectedMonth = filters.month,
            searchQuery = filters.query,
            typeFilter = filters.type,
            selectedCategoryId = filters.categoryId,
            filterUncategorizedOnly = filters.uncategorizedOnly,
            preferences = prefs,
            currency = currency,
            categories = categories,
            dayGroups = groups
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState()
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

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setTypeFilter(filter: LedgerTypeFilter) {
        typeFilter.value = filter
    }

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

    private data class FilterParams(
        val month: YearMonth,
        val query: String,
        val type: LedgerTypeFilter,
        val categoryId: Long?,
        val uncategorizedOnly: Boolean
    )
}
