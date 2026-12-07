package app.obol.ui.screens.transactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.domain.model.Category
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import app.obol.ui.components.CurrencyText
import app.obol.ui.components.EmptyStateCard
import app.obol.ui.components.MonthSelectorBar
import app.obol.ui.components.TransactionSheet
import app.obol.ui.icons.CategoryIcons
import app.obol.ui.theme.LocalObolColors
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TransactionsScreen(
    viewModel: TransactionsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var showNewSheet by remember { mutableStateOf(false) }

    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showNewSheet = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "Add transaction")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Ledger",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            item {
                MonthSelectorBar(
                    selectedMonth = state.selectedMonth,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onResetToCurrentMonth = viewModel::resetToCurrentMonth
                )
            }

            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    placeholder = { Text("Search note, category, or amount") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.typeFilter == LedgerTypeFilter.ALL,
                            onClick = { viewModel.setTypeFilter(LedgerTypeFilter.ALL) },
                            label = { Text("All") }
                        )
                        FilterChip(
                            selected = state.typeFilter == LedgerTypeFilter.EXPENSES,
                            onClick = { viewModel.setTypeFilter(LedgerTypeFilter.EXPENSES) },
                            label = { Text("Expenses") }
                        )
                        FilterChip(
                            selected = state.typeFilter == LedgerTypeFilter.INCOME,
                            onClick = { viewModel.setTypeFilter(LedgerTypeFilter.INCOME) },
                            label = { Text("Income") }
                        )
                    }

                    if (state.preferences.complexityMode == ComplexityMode.DETAILED) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.selectedCategoryId == null && !state.filterUncategorizedOnly,
                                onClick = viewModel::selectAllCategories,
                                label = { Text("All categories") }
                            )
                            FilterChip(
                                selected = state.filterUncategorizedOnly,
                                onClick = viewModel::selectUncategorizedFilter,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Label,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Uncategorized") }
                            )
                            state.categories.filter { !it.isHidden }.forEach { cat ->
                                FilterChip(
                                    selected = state.selectedCategoryId == cat.id,
                                    onClick = { viewModel.selectCategoryFilter(cat.id) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = CategoryIcons.resolve(cat.iconKey),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(cat.name) }
                                )
                            }
                        }
                    }
                }
            }

            if (state.dayGroups.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = "No matching entries",
                        subtitle = if (state.searchQuery.isNotBlank()) {
                            "Try clearing your search or switching months."
                        } else {
                            "Log an expense or income entry with the + button."
                        },
                        actionLabel = "Add Entry",
                        onAction = { showNewSheet = true }
                    )
                }
            } else {
                items(
                    items = state.dayGroups,
                    key = { it.date.toEpochDay() }
                ) { group ->
                    DayGroupCard(
                        group = group,
                        currency = state.currency,
                        complexityMode = state.preferences.complexityMode,
                        categoryMap = categoryMap,
                        onClickTransaction = { editingTransaction = it },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    if (showNewSheet || editingTransaction != null) {
        val defaultDate = remember(state.selectedMonth) {
            val now = LocalDate.now()
            if (YearMonth.from(now) == state.selectedMonth) now else state.selectedMonth.atDay(1)
        }
        TransactionSheet(
            initialTransaction = editingTransaction,
            defaultDate = defaultDate,
            currency = state.currency,
            complexityMode = state.preferences.complexityMode,
            categories = state.categories,
            onSave = { tx ->
                viewModel.saveTransaction(tx)
                showNewSheet = false
                editingTransaction = null
            },
            onDelete = editingTransaction?.let { existing ->
                {
                    viewModel.deleteTransaction(existing)
                    editingTransaction = null
                    scope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = "Entry deleted",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.restoreTransaction(existing)
                        }
                    }
                }
            },
            onDismiss = {
                showNewSheet = false
                editingTransaction = null
            }
        )
    }
}

@Composable
private fun DayGroupCard(
    group: DayTransactionGroup,
    currency: CurrencySpec,
    complexityMode: ComplexityMode,
    categoryMap: Map<Long, Category>,
    onClickTransaction: (Transaction) -> Unit,
    modifier: Modifier = Modifier
) {
    val obolColors = LocalObolColors.current
    val dayHeader = remember(group.date) {
        val today = LocalDate.now()
        when (group.date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> group.date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = dayHeader,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            CurrencyText(
                amount = group.netAmount,
                currency = currency,
                showPlusSign = group.netAmount > BigDecimal.ZERO,
                style = MaterialTheme.typography.labelLarge,
                color = if (group.netAmount > BigDecimal.ZERO) {
                    obolColors.income
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                group.transactions.forEachIndexed { index, tx ->
                    val isIncome = tx.type == TransactionType.INCOME
                    val category = tx.categoryId?.let { categoryMap[it] }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onClickTransaction(tx) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = if (isIncome) {
                                    obolColors.incomeContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                shape = if (complexityMode == ComplexityMode.DETAILED) {
                                    RoundedCornerShape(12.dp)
                                } else {
                                    CircleShape
                                }
                            ) {
                                val icon = if (complexityMode == ComplexityMode.DETAILED && category != null) {
                                    CategoryIcons.resolve(category.iconKey)
                                } else if (complexityMode == ComplexityMode.DETAILED) {
                                    Icons.AutoMirrored.Rounded.Label
                                } else if (isIncome) {
                                    Icons.Rounded.ArrowDownward
                                } else {
                                    Icons.Rounded.ArrowUpward
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isIncome) obolColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(9.dp)
                                        .size(18.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val title = tx.note.ifBlank {
                                    if (complexityMode == ComplexityMode.DETAILED) {
                                        category?.name ?: "Uncategorized"
                                    } else if (isIncome) {
                                        "Income"
                                    } else {
                                        "Expense"
                                    }
                                }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (complexityMode == ComplexityMode.DETAILED) {
                                    Text(
                                        text = category?.name ?: "Uncategorized",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        CurrencyText(
                            amount = if (isIncome) tx.amount else tx.amount.negate(),
                            currency = currency,
                            showPlusSign = isIncome,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isIncome) obolColors.income else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (index < group.transactions.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    }
                }
            }
        }
    }
}
