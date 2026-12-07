package app.obol.ui.screens.periodic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.domain.math.AmortizationCalculator
import app.obol.domain.math.CurrencyFormatter
import app.obol.domain.model.Category
import app.obol.domain.model.CategoryType
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.RenewalInfo
import app.obol.ui.components.CurrencyText
import app.obol.ui.components.EmptyStateCard
import app.obol.ui.components.ObolIconBadge
import app.obol.ui.components.ObolScreenHeader
import app.obol.ui.components.PeriodicExpenseSheet
import app.obol.ui.components.SectionHeader
import app.obol.ui.components.formatRenewalBadge
import app.obol.ui.icons.CategoryIcons
import app.obol.ui.theme.LocalObolColors
import app.obol.ui.theme.tabularNumerals
import kotlinx.coroutines.launch
import java.math.BigDecimal

@Composable
fun PeriodicScreen(
    viewModel: PeriodicViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val obolColors = LocalObolColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editingExpense by remember { mutableStateOf<PeriodicExpense?>(null) }
    var showNewSheet by remember { mutableStateOf(false) }

    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showNewSheet = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "Add recurring expense")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ObolScreenHeader(title = "Recurring")
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = obolColors.amortizedContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoMode,
                                contentDescription = null,
                                tint = obolColors.onAmortizedContainer
                            )
                            Text(
                                text = if (state.isCategoryFiltered && state.activeFilterLabel != null) {
                                    "${state.activeFilterLabel} · Monthly Burn"
                                } else {
                                    "Monthly Recurring Burn"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = obolColors.onAmortizedContainer
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CurrencyText(
                                amount = state.totalMonthlyAmortized,
                                currency = state.currency,
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = obolColors.onAmortizedContainer
                            )
                            Text(
                                text = "/ month",
                                style = MaterialTheme.typography.titleMedium,
                                color = obolColors.onAmortizedContainer.copy(alpha = 0.8f),
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                        Text(
                            text = "${CurrencyFormatter.format(state.totalAnnualized, state.currency)}/year · Factored automatically into your monthly budget without double-counting lump-sum purchases.",
                            style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                            color = obolColors.onAmortizedContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            if (state.preferences.complexityMode == ComplexityMode.DETAILED && state.hasAnyItems) {
                item {
                    val filterCategories = remember(state.categories) {
                        state.categories.filter { cat ->
                            !cat.isHidden &&
                                (cat.type == CategoryType.EXPENSE || cat.type == CategoryType.BOTH)
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.selectedCategoryId == null && !state.filterUncategorizedOnly,
                            onClick = viewModel::selectAllCategories,
                            label = { Text("All") }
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
                        filterCategories.forEach { cat ->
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

            if (state.activeItems.isEmpty() && state.pausedItems.isEmpty()) {
                item {
                    if (state.hasAnyItems && state.isCategoryFiltered) {
                        EmptyStateCard(
                            icon = Icons.Rounded.AutoMode,
                            title = "No matching recurring items",
                            subtitle = "No recurring bills match ${state.activeFilterLabel ?: "this filter"}.",
                            actionLabel = "Show all",
                            onAction = viewModel::selectAllCategories
                        )
                    } else {
                        EmptyStateCard(
                            icon = Icons.Rounded.AutoMode,
                            title = "Smooth out recurring & non-monthly costs",
                            subtitle = "Track subscriptions, supplements every 3.5 months, car maintenance every 6 months, or annual renewals. Tag them with any category like Subscriptions.",
                            actionLabel = "Add Recurring Expense",
                            onAction = { showNewSheet = true }
                        )
                    }
                }
            } else {
                if (state.activeItems.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Active (${state.activeItems.size})")
                    }
                    items(state.activeItems, key = { it.id }) { item ->
                        PeriodicExpenseCard(
                            expense = item,
                            currency = state.currency,
                            complexityMode = state.preferences.complexityMode,
                            category = item.categoryId?.let { categoryMap[it] },
                            renewalInfo = state.renewalById[item.id],
                            onToggleActive = { active -> viewModel.toggleActive(item, active) },
                            onClick = { editingExpense = item },
                            modifier = Modifier.animateItem()
                        )
                    }
                }

                if (state.pausedItems.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Paused (${state.pausedItems.size})")
                    }
                    items(state.pausedItems, key = { it.id }) { item ->
                        PeriodicExpenseCard(
                            expense = item,
                            currency = state.currency,
                            complexityMode = state.preferences.complexityMode,
                            category = item.categoryId?.let { categoryMap[it] },
                            renewalInfo = null,
                            onToggleActive = { active -> viewModel.toggleActive(item, active) },
                            onClick = { editingExpense = item },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    if (showNewSheet || editingExpense != null) {
        PeriodicExpenseSheet(
            initialExpense = editingExpense,
            currency = state.currency,
            complexityMode = state.preferences.complexityMode,
            categories = state.categories,
            onSave = { item ->
                viewModel.savePeriodicExpense(item)
                showNewSheet = false
                editingExpense = null
            },
            onDelete = editingExpense?.let { existing ->
                {
                    viewModel.deletePeriodicExpense(existing)
                    editingExpense = null
                    scope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = "Recurring expense deleted",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.restorePeriodicExpense(existing)
                        }
                    }
                }
            },
            onDismiss = {
                showNewSheet = false
                editingExpense = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodicExpenseCard(
    expense: PeriodicExpense,
    currency: CurrencySpec,
    complexityMode: ComplexityMode,
    category: Category?,
    renewalInfo: RenewalInfo?,
    onToggleActive: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obolColors = LocalObolColors.current
    val monthlyCost = remember(expense, currency) {
        AmortizationCalculator.monthlyEquivalent(expense, currency.fractionDigits)
    }
    val cycleText = remember(expense, currency) {
        val total = CurrencyFormatter.format(expense.totalCost, currency)
        val intervalStr = CurrencyFormatter.formatCompactNumber(expense.intervalValue, 2)
        val unitLabel = if (expense.intervalValue.compareTo(BigDecimal.ONE) == 0) {
            expense.intervalUnit.labelSingular
        } else {
            expense.intervalUnit.labelPlural
        }
        "$total every $intervalStr $unitLabel"
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (expense.isActive) 1f else 0.6f)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                val icon = if (complexityMode == ComplexityMode.DETAILED && category != null) {
                    CategoryIcons.resolve(category.iconKey)
                } else {
                    Icons.Rounded.AutoMode
                }
                ObolIconBadge(
                    icon = icon,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (expense.isActive) {
                        obolColors.amortized
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = expense.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = cycleText,
                        style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val showCategory = complexityMode == ComplexityMode.DETAILED
                    val activeRenewal = renewalInfo?.takeIf { expense.isActive }
                    if (showCategory || activeRenewal != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (showCategory) {
                                Text(
                                    text = category?.name ?: "Uncategorized",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                            }
                            if (activeRenewal != null) {
                                val dueSoon = !activeRenewal.isFutureStart && activeRenewal.daysUntil <= 7L
                                Surface(
                                    color = if (dueSoon) {
                                        obolColors.warningContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = formatRenewalBadge(activeRenewal),
                                        style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                        color = if (dueSoon) {
                                            obolColors.warning
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    CurrencyText(
                        amount = monthlyCost,
                        currency = currency,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (expense.isActive) obolColors.amortized else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "/ month",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = expense.isActive,
                    onCheckedChange = onToggleActive
                )
            }
        }
    }
}
