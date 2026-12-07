package app.obol.ui.screens.overview

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.domain.math.AmortizationCalculator
import app.obol.domain.math.CurrencyFormatter
import app.obol.domain.model.Category
import app.obol.domain.model.CategorySpending
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.MonthlyBudgetSummary
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.PeriodicKind
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import app.obol.ui.components.BudgetCapDialog
import app.obol.ui.components.CurrencyText
import app.obol.ui.components.DualSegmentBudgetBar
import app.obol.ui.components.EmptyStateCard
import app.obol.ui.components.MonthSelectorBar
import app.obol.ui.components.ObolCoinMark
import app.obol.ui.components.PaceBadge
import app.obol.ui.components.PeriodicExpenseSheet
import app.obol.ui.components.SectionHeader
import app.obol.ui.components.TransactionSheet
import app.obol.ui.icons.CategoryIcons
import app.obol.ui.theme.LocalObolColors
import app.obol.ui.theme.tabularNumerals
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun OverviewScreen(
    viewModel: OverviewViewModel,
    onNavigateToLedger: () -> Unit,
    onNavigateToPeriodic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.summary

    var showBudgetDialog by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var showNewTransactionSheet by remember { mutableStateOf(false) }
    var editingPeriodic by remember { mutableStateOf<PeriodicExpense?>(null) }
    var showNewPeriodicSheet by remember { mutableStateOf(false) }
    var newPeriodicKind by remember { mutableStateOf(PeriodicKind.PERIODIC) }
    var fabExpanded by remember { mutableStateOf(false) }
    var expandedCategoryKey by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedVisibility(
                    visible = fabExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(10.dp),
                                tonalElevation = 2.dp
                            ) {
                                Text(
                                    text = "Subscription",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            SmallFloatingActionButton(
                                onClick = {
                                    fabExpanded = false
                                    newPeriodicKind = PeriodicKind.SUBSCRIPTION
                                    showNewPeriodicSheet = true
                                },
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ) {
                                Icon(Icons.Rounded.Subscriptions, contentDescription = "Add subscription")
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(10.dp),
                                tonalElevation = 2.dp
                            ) {
                                Text(
                                    text = "Periodic Expense",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            SmallFloatingActionButton(
                                onClick = {
                                    fabExpanded = false
                                    newPeriodicKind = PeriodicKind.PERIODIC
                                    showNewPeriodicSheet = true
                                },
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ) {
                                Icon(Icons.Rounded.AutoMode, contentDescription = "Add periodic expense")
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(10.dp),
                                tonalElevation = 2.dp
                            ) {
                                Text(
                                    text = "Expense / Income",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            SmallFloatingActionButton(
                                onClick = {
                                    fabExpanded = false
                                    showNewTransactionSheet = true
                                },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = "Add transaction")
                            }
                        }
                    }
                }

                FloatingActionButton(
                    onClick = { fabExpanded = !fabExpanded }
                ) {
                    Icon(
                        imageVector = if (fabExpanded) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = "Add item"
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ObolCoinMark(size = 30.dp)
                        Text(
                            text = "Obol",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = viewModel::toggleComplexityMode)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (state.preferences.complexityMode == ComplexityMode.SIMPLE) {
                                    "Simple"
                                } else {
                                    "Detailed"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item {
                MonthSelectorBar(
                    selectedMonth = state.selectedMonth,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onResetToCurrentMonth = viewModel::resetToCurrentMonth
                )
            }

            if (summary != null) {
                item {
                    HeroBudgetCard(
                        summary = summary,
                        currency = state.currency,
                        isCurrentMonth = state.selectedMonth == YearMonth.now(),
                        onEditBudgetCap = { showBudgetDialog = true }
                    )
                }

                item {
                    AnimatedContent(
                        targetState = state.preferences.complexityMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "ComplexityModeSwitch"
                    ) { mode ->
                        if (mode == ComplexityMode.SIMPLE) {
                            SimpleCashflowSection(
                                summary = summary,
                                currency = state.currency,
                                transactions = state.monthTransactions,
                                onViewAllLedger = onNavigateToLedger,
                                onViewPeriodic = onNavigateToPeriodic,
                                onEditTransaction = { editingTransaction = it },
                                onAddTransaction = { showNewTransactionSheet = true }
                            )
                        } else {
                            DetailedHeaderBanner(
                                hasAmortized = summary.amortizedExpenses > BigDecimal.ZERO,
                                amortizedAmount = summary.amortizedExpenses,
                                currency = state.currency,
                                onViewPeriodic = onNavigateToPeriodic
                            )
                        }
                    }
                }

                if (state.preferences.complexityMode == ComplexityMode.DETAILED) {
                    if (summary.categoryBreakdowns.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                title = "No spending recorded yet",
                                subtitle = "Add an expense or a periodic amortized item to see your categorized breakdown.",
                                actionLabel = "Add Entry",
                                onAction = { showNewTransactionSheet = true }
                            )
                        }
                    } else {
                        items(
                            items = summary.categoryBreakdowns,
                            key = { it.categoryId?.toString() ?: "uncategorized" }
                        ) { breakdown ->
                            val key = breakdown.categoryId?.toString() ?: "uncategorized"
                            val isExpanded = expandedCategoryKey == key
                            CategoryBreakdownCard(
                                breakdown = breakdown,
                                currency = state.currency,
                                expanded = isExpanded,
                                onToggleExpand = {
                                    expandedCategoryKey = if (isExpanded) null else key
                                },
                                onEditTransaction = { editingTransaction = it },
                                onEditPeriodic = { editingPeriodic = it }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBudgetDialog) {
        BudgetCapDialog(
            currentCap = state.preferences.monthlyBudgetCap,
            currency = state.currency,
            onSave = { newCap ->
                viewModel.updateBudgetCap(newCap)
                showBudgetDialog = false
            },
            onDismiss = { showBudgetDialog = false }
        )
    }

    if (showNewTransactionSheet || editingTransaction != null) {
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
                showNewTransactionSheet = false
                editingTransaction = null
            },
            onDelete = editingTransaction?.let { existing ->
                {
                    viewModel.deleteTransaction(existing)
                    editingTransaction = null
                }
            },
            onDismiss = {
                showNewTransactionSheet = false
                editingTransaction = null
            }
        )
    }

    if (showNewPeriodicSheet || editingPeriodic != null) {
        PeriodicExpenseSheet(
            initialExpense = editingPeriodic,
            defaultKind = newPeriodicKind,
            currency = state.currency,
            complexityMode = state.preferences.complexityMode,
            categories = state.categories,
            onSave = { item ->
                viewModel.savePeriodicExpense(item)
                showNewPeriodicSheet = false
                editingPeriodic = null
            },
            onDelete = editingPeriodic?.let { existing ->
                {
                    viewModel.deletePeriodicExpense(existing)
                    editingPeriodic = null
                }
            },
            onDismiss = {
                showNewPeriodicSheet = false
                editingPeriodic = null
            }
        )
    }
}

@Composable
private fun HeroBudgetCard(
    summary: MonthlyBudgetSummary,
    currency: CurrencySpec,
    isCurrentMonth: Boolean,
    onEditBudgetCap: () -> Unit
) {
    val obolColors = LocalObolColors.current
    val isOverBudget = summary.budgetCap > BigDecimal.ZERO && summary.remainingBudget < BigDecimal.ZERO

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PaceBadge(status = summary.paceStatus)

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onEditBudgetCap)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (summary.budgetCap > BigDecimal.ZERO) {
                                "Cap ${CurrencyFormatter.format(summary.budgetCap, currency)}"
                            } else {
                                "Set target"
                            },
                            style = MaterialTheme.typography.labelMedium.tabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit budget target",
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (summary.budgetCap > BigDecimal.ZERO) {
                        if (isOverBudget) "Over monthly target" else "Remaining this month"
                    } else {
                        "Total monthly burn"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val primaryFigure = if (summary.budgetCap > BigDecimal.ZERO) {
                    summary.remainingBudget
                } else {
                    summary.totalSpent
                }
                CurrencyText(
                    amount = primaryFigure,
                    currency = currency,
                    style = MaterialTheme.typography.displayLarge,
                    color = if (isOverBudget) obolColors.overBudget else MaterialTheme.colorScheme.onSurface
                )
            }

            if (summary.budgetCap > BigDecimal.ZERO) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DualSegmentBudgetBar(
                        oneOffAmount = summary.oneOffExpenses,
                        amortizedAmount = summary.amortizedExpenses,
                        budgetCap = summary.budgetCap,
                        pacePercentOfMonth = summary.pacePercentOfMonth,
                        showPaceMarker = isCurrentMonth,
                        isOverBudget = isOverBudget
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${CurrencyFormatter.format(summary.totalSpent, currency)} spent (${summary.percentUsed.toPlainString()}%)",
                            style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isCurrentMonth && summary.remainingBudget > BigDecimal.ZERO) {
                            Text(
                                text = "${CurrencyFormatter.format(summary.dailySafeSpend, currency)}/day left",
                                style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendMetric(
                    dotColor = if (isOverBudget) obolColors.overBudget else MaterialTheme.colorScheme.primary,
                    label = "One-time",
                    amount = summary.oneOffExpenses,
                    currency = currency,
                    modifier = Modifier.weight(1f)
                )
                LegendMetric(
                    dotColor = obolColors.amortized,
                    label = "Recurring",
                    amount = summary.amortizedExpenses,
                    currency = currency,
                    modifier = Modifier.weight(1f)
                )
                LegendMetric(
                    dotColor = obolColors.income,
                    label = "Income",
                    amount = summary.totalIncome,
                    currency = currency,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LegendMetric(
    dotColor: Color,
    label: String,
    amount: BigDecimal,
    currency: CurrencySpec,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(dotColor, CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        CurrencyText(
            amount = amount,
            currency = currency,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun CurrencyText(
    amount: BigDecimal,
    currency: CurrencySpec,
    style: androidx.compose.ui.text.TextStyle,
    fontWeight: FontWeight
) {
    CurrencyText(
        amount = amount,
        currency = currency,
        style = style.copy(fontWeight = fontWeight)
    )
}

@Composable
private fun SimpleCashflowSection(
    summary: MonthlyBudgetSummary,
    currency: CurrencySpec,
    transactions: List<Transaction>,
    onViewAllLedger: () -> Unit,
    onViewPeriodic: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onAddTransaction: () -> Unit
) {
    val obolColors = LocalObolColors.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Monthly Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                // Money In row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = obolColors.incomeContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = obolColors.income,
                                modifier = Modifier
                                    .padding(7.dp)
                                    .size(16.dp)
                            )
                        }
                        Text(
                            text = "Money In",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    CurrencyText(
                        amount = summary.totalIncome,
                        currency = currency,
                        showPlusSign = summary.totalIncome > BigDecimal.ZERO,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = obolColors.income
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "OUTGOING",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Distinct One-Time Expenses sub-card
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onViewAllLedger)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .padding(7.dp)
                                            .size(16.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "One-Time Expenses",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val entryLabel = if (summary.oneOffExpenseCount == 1) "entry" else "entries"
                                    Text(
                                        text = "${summary.oneOffExpenseCount} $entryLabel this month",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CurrencyText(
                                    amount = summary.oneOffExpenses.negate(),
                                    currency = currency,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open ledger",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Distinct Recurring Costs sub-card
                    Surface(
                        color = obolColors.amortizedContainer.copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onViewPeriodic)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        color = obolColors.amortizedContainer,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoMode,
                                            contentDescription = null,
                                            tint = obolColors.onAmortizedContainer,
                                            modifier = Modifier
                                                .padding(7.dp)
                                                .size(16.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Recurring Costs",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Monthly share",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${CurrencyFormatter.format(summary.amortizedExpenses.negate(), currency)}/mo",
                                        style = MaterialTheme.typography.titleSmall.tabularNumerals(),
                                        fontWeight = FontWeight.SemiBold,
                                        color = obolColors.amortized
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Manage recurring",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = obolColors.onAmortizedContainer.copy(alpha = 0.14f)
                            )

                            Column(
                                modifier = Modifier.padding(start = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Subscriptions (${summary.activeSubscriptionCount})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${CurrencyFormatter.format(summary.subscriptionExpenses, currency)}/mo",
                                        style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Periodic Amortized (${summary.activePeriodicCount})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${CurrencyFormatter.format(summary.periodicOnlyExpenses, currency)}/mo",
                                        style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Net Cashflow",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Income − All Outgoing",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    CurrencyText(
                        amount = summary.netCashflow,
                        currency = currency,
                        showPlusSign = true,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (summary.netCashflow >= BigDecimal.ZERO) obolColors.income else obolColors.overBudget
                    )
                }
            }
        }

        SectionHeader(
            title = "Recent Activity",
            trailing = {
                if (transactions.isNotEmpty()) {
                    TextButton(onClick = onViewAllLedger) {
                        Text("See all")
                    }
                }
            }
        )

        if (transactions.isEmpty()) {
            EmptyStateCard(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                title = "Clean slate for this month",
                subtitle = "Tap + to record an expense, income entry, or periodic amortized purchase.",
                actionLabel = "Add Entry",
                onAction = onAddTransaction
            )
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    val preview = transactions.take(6)
                    preview.forEachIndexed { index, tx ->
                        SimpleTransactionRow(
                            transaction = tx,
                            currency = currency,
                            onClick = { onEditTransaction(tx) }
                        )
                        if (index < preview.lastIndex) {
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
}

@Composable
private fun SimpleTransactionRow(
    transaction: Transaction,
    currency: CurrencySpec,
    onClick: () -> Unit
) {
    val obolColors = LocalObolColors.current
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }
    val isIncome = transaction.type == TransactionType.INCOME

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                color = if (isIncome) obolColors.incomeContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = if (isIncome) obolColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = transaction.note.ifBlank { if (isIncome) "Income" else "Expense" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = transaction.date.format(dateFormatter),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        CurrencyText(
            amount = if (isIncome) transaction.amount else transaction.amount.negate(),
            currency = currency,
            showPlusSign = isIncome,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isIncome) obolColors.income else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DetailedHeaderBanner(
    hasAmortized: Boolean,
    amortizedAmount: BigDecimal,
    currency: CurrencySpec,
    onViewPeriodic: () -> Unit
) {
    SectionHeader(
        title = "Category Breakdown",
        trailing = {
            if (hasAmortized) {
                Surface(
                    color = LocalObolColors.current.amortizedContainer,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onViewPeriodic)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoMode,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = LocalObolColors.current.onAmortizedContainer
                        )
                        Text(
                            text = "${CurrencyFormatter.format(amortizedAmount, currency)}/mo",
                            style = MaterialTheme.typography.labelMedium.tabularNumerals(),
                            color = LocalObolColors.current.onAmortizedContainer
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun CategoryBreakdownCard(
    breakdown: CategorySpending,
    currency: CurrencySpec,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onEditPeriodic: (PeriodicExpense) -> Unit
) {
    val obolColors = LocalObolColors.current
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onToggleExpand)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        Icon(
                            imageVector = CategoryIcons.resolve(breakdown.iconKey),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = breakdown.categoryName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val detailParts = buildList {
                            if (breakdown.oneOffAmount > BigDecimal.ZERO) {
                                add("One-time ${CurrencyFormatter.format(breakdown.oneOffAmount, currency)}")
                            }
                            if (breakdown.amortizedAmount > BigDecimal.ZERO) {
                                add("Recurring ${CurrencyFormatter.format(breakdown.amortizedAmount, currency)}/mo")
                            }
                        }
                        Text(
                            text = detailParts.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        CurrencyText(
                            amount = breakdown.totalAmount,
                            currency = currency,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "${breakdown.shareOfSpendingPercent.toPlainString()}%",
                            style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    breakdown.periodicItems.forEach { item ->
                        val monthly = AmortizationCalculator.monthlyEquivalent(item, currency.fractionDigits)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onEditPeriodic(item) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = obolColors.amortizedContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (item.kind == PeriodicKind.SUBSCRIPTION) {
                                            "Subscription"
                                        } else {
                                            "Periodic"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = obolColors.onAmortizedContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${CurrencyFormatter.format(monthly, currency)}/mo",
                                style = MaterialTheme.typography.bodyMedium.tabularNumerals(),
                                fontWeight = FontWeight.Medium,
                                color = obolColors.amortized
                            )
                        }
                    }

                    breakdown.transactions.forEach { tx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onEditTransaction(tx) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.note.ifBlank { breakdown.categoryName },
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tx.date.format(dateFormatter),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            CurrencyText(
                                amount = tx.amount,
                                currency = currency,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                    }
                }
            }
        }
    }
}
