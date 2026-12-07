package app.obol.ui.screens.periodic

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.PeriodicKind
import app.obol.ui.components.CurrencyText
import app.obol.ui.components.EmptyStateCard
import app.obol.ui.components.PeriodicExpenseSheet
import app.obol.ui.components.SectionHeader
import app.obol.ui.icons.CategoryIcons
import app.obol.ui.theme.LocalObolColors
import app.obol.ui.theme.tabularNumerals
import java.math.BigDecimal

@Composable
fun PeriodicScreen(
    viewModel: PeriodicViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val obolColors = LocalObolColors.current

    var editingExpense by remember { mutableStateOf<PeriodicExpense?>(null) }
    var showNewSheet by remember { mutableStateOf(false) }

    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }

    val activeItems = if (state.selectedTab == PeriodicKind.PERIODIC) {
        state.periodicActiveItems
    } else {
        state.subscriptionActiveItems
    }
    val pausedItems = if (state.selectedTab == PeriodicKind.PERIODIC) {
        state.periodicPausedItems
    } else {
        state.subscriptionPausedItems
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(onClick = { showNewSheet = true }) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (state.selectedTab == PeriodicKind.SUBSCRIPTION) {
                        "Add subscription"
                    } else {
                        "Add periodic expense"
                    }
                )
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
                Text(
                    text = "Recurring",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf(
                        PeriodicKind.PERIODIC to "Periodic (${state.periodicActiveItems.size + state.periodicPausedItems.size})",
                        PeriodicKind.SUBSCRIPTION to "Subscriptions (${state.subscriptionActiveItems.size + state.subscriptionPausedItems.size})"
                    )
                    tabs.forEachIndexed { index, (kind, label) ->
                        SegmentedButton(
                            selected = state.selectedTab == kind,
                            onClick = { viewModel.selectTab(kind) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                            icon = {
                                Icon(
                                    imageVector = if (kind == PeriodicKind.PERIODIC) {
                                        Icons.Rounded.AutoMode
                                    } else {
                                        Icons.Rounded.Subscriptions
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = obolColors.amortizedContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                text = "Total Monthly Recurring",
                                style = MaterialTheme.typography.labelLarge,
                                color = obolColors.onAmortizedContainer
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CurrencyText(
                                amount = state.totalMonthlyRecurring,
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RecurringSplitPill(
                                label = "Periodic",
                                amount = state.periodicMonthlyTotal,
                                currency = state.currency,
                                selected = state.selectedTab == PeriodicKind.PERIODIC,
                                onClick = { viewModel.selectTab(PeriodicKind.PERIODIC) },
                                modifier = Modifier.weight(1f)
                            )
                            RecurringSplitPill(
                                label = "Subscriptions",
                                amount = state.subscriptionMonthlyTotal,
                                currency = state.currency,
                                selected = state.selectedTab == PeriodicKind.SUBSCRIPTION,
                                onClick = { viewModel.selectTab(PeriodicKind.SUBSCRIPTION) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = "${CurrencyFormatter.format(state.totalAnnualized, state.currency)}/year · Factored into your monthly budget automatically.",
                            style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                            color = obolColors.onAmortizedContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            item {
                AnimatedContent(
                    targetState = state.selectedTab,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val slideIn = slideInHorizontally { width -> if (forward) width / 6 else -width / 6 }
                        val slideOut = slideOutHorizontally { width -> if (forward) -width / 6 else width / 6 }
                        (slideIn + fadeIn()) togetherWith (slideOut + fadeOut())
                    },
                    label = "PeriodicTabContent"
                ) { tab ->
                    val tabActive = if (tab == PeriodicKind.PERIODIC) {
                        state.periodicActiveItems
                    } else {
                        state.subscriptionActiveItems
                    }
                    val tabPaused = if (tab == PeriodicKind.PERIODIC) {
                        state.periodicPausedItems
                    } else {
                        state.subscriptionPausedItems
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (tabActive.isEmpty() && tabPaused.isEmpty()) {
                            if (tab == PeriodicKind.PERIODIC) {
                                EmptyStateCard(
                                    icon = Icons.Rounded.AutoMode,
                                    title = "Smooth out non-monthly purchases",
                                    subtitle = "Track supplements every 3.5 months, car maintenance every 6 months, or annual renewals. Obol spreads them cleanly across every month.",
                                    actionLabel = "Add Periodic Expense",
                                    onAction = { showNewSheet = true }
                                )
                            } else {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Subscriptions,
                                    title = "Track recurring subscriptions",
                                    subtitle = "Keep streaming, cloud storage, gym, phone plans, and annual memberships in one clear place.",
                                    actionLabel = "Add Subscription",
                                    onAction = { showNewSheet = true }
                                )
                            }
                        } else {
                            if (tabActive.isNotEmpty()) {
                                SectionHeader(title = "Active (${tabActive.size})")
                                tabActive.forEach { item ->
                                    PeriodicExpenseCard(
                                        expense = item,
                                        currency = state.currency,
                                        complexityMode = state.preferences.complexityMode,
                                        category = item.categoryId?.let { categoryMap[it] },
                                        onToggleActive = { active -> viewModel.toggleActive(item, active) },
                                        onClick = { editingExpense = item }
                                    )
                                }
                            }

                            if (tabPaused.isNotEmpty()) {
                                SectionHeader(title = "Paused (${tabPaused.size})")
                                tabPaused.forEach { item ->
                                    PeriodicExpenseCard(
                                        expense = item,
                                        currency = state.currency,
                                        complexityMode = state.preferences.complexityMode,
                                        category = item.categoryId?.let { categoryMap[it] },
                                        onToggleActive = { active -> viewModel.toggleActive(item, active) },
                                        onClick = { editingExpense = item }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewSheet || editingExpense != null) {
        PeriodicExpenseSheet(
            initialExpense = editingExpense,
            defaultKind = state.selectedTab,
            currency = state.currency,
            complexityMode = state.preferences.complexityMode,
            categories = state.categories,
            onSave = { item ->
                viewModel.savePeriodicExpense(item)
                viewModel.selectTab(item.kind)
                showNewSheet = false
                editingExpense = null
            },
            onDelete = editingExpense?.let { existing ->
                {
                    viewModel.deletePeriodicExpense(existing)
                    editingExpense = null
                }
            },
            onDismiss = {
                showNewSheet = false
                editingExpense = null
            }
        )
    }
}

@Composable
private fun RecurringSplitPill(
    label: String,
    amount: BigDecimal,
    currency: CurrencySpec,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obolColors = LocalObolColors.current
    Surface(
        color = if (selected) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.42f)
        },
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    obolColors.onAmortizedContainer.copy(alpha = 0.85f)
                }
            )
            Text(
                text = "${CurrencyFormatter.format(amount, currency)}/mo",
                style = MaterialTheme.typography.titleSmall.tabularNumerals(),
                fontWeight = FontWeight.SemiBold,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    obolColors.onAmortizedContainer
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PeriodicExpenseCard(
    expense: PeriodicExpense,
    currency: CurrencySpec,
    complexityMode: ComplexityMode,
    category: Category?,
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
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    val icon = if (complexityMode == ComplexityMode.DETAILED && category != null) {
                        CategoryIcons.resolve(category.iconKey)
                    } else if (expense.kind == PeriodicKind.SUBSCRIPTION) {
                        Icons.Rounded.Subscriptions
                    } else {
                        Icons.Rounded.AutoMode
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (expense.isActive) obolColors.amortized else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                    if (complexityMode == ComplexityMode.DETAILED) {
                        Text(
                            text = category?.name ?: "Uncategorized",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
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
