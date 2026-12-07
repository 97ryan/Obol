package app.obol.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.obol.domain.math.AmortizationCalculator
import app.obol.domain.math.CurrencyFormatter
import app.obol.domain.model.Category
import app.obol.domain.model.CategoryType
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.PeriodicKind
import app.obol.domain.model.RecurrenceUnit
import app.obol.ui.icons.CategoryIcons
import app.obol.ui.theme.LocalObolColors
import app.obol.ui.theme.tabularNumerals
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PeriodicExpenseSheet(
    initialExpense: PeriodicExpense?,
    currency: CurrencySpec,
    complexityMode: ComplexityMode,
    categories: List<Category>,
    onSave: (PeriodicExpense) -> Unit,
    onDelete: ((PeriodicExpense) -> Unit)? = null,
    onDismiss: () -> Unit,
    defaultKind: PeriodicKind = PeriodicKind.PERIODIC
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialExpense != null
    val obolColors = LocalObolColors.current

    var kind by remember(initialExpense, defaultKind) {
        mutableStateOf(initialExpense?.kind ?: defaultKind)
    }
    var name by remember(initialExpense) { mutableStateOf(initialExpense?.name ?: "") }
    var costInput by remember(initialExpense) {
        mutableStateOf(
            initialExpense?.totalCost?.let {
                CurrencyFormatter.formatCompactNumber(it, currency.fractionDigits)
            } ?: ""
        )
    }
    var intervalInput by remember(initialExpense, defaultKind) {
        mutableStateOf(
            initialExpense?.intervalValue?.let {
                CurrencyFormatter.formatCompactNumber(it, 2)
            } ?: if (defaultKind == PeriodicKind.SUBSCRIPTION) "1" else ""
        )
    }
    var intervalUnit by remember(initialExpense) {
        mutableStateOf(initialExpense?.intervalUnit ?: RecurrenceUnit.MONTHS)
    }
    var selectedCategoryId by remember(initialExpense) {
        mutableStateOf(initialExpense?.categoryId)
    }
    var startDate by remember(initialExpense) {
        mutableStateOf(initialExpense?.startDate ?: LocalDate.now())
    }
    var isActive by remember(initialExpense) {
        mutableStateOf(initialExpense?.isActive ?: true)
    }
    var note by remember(initialExpense) {
        mutableStateOf(initialExpense?.note ?: "")
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var costError by remember { mutableStateOf<String?>(null) }
    var intervalError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedCost = remember(costInput) { CurrencyFormatter.parseDecimalInput(costInput) }
    val parsedInterval = remember(intervalInput) { CurrencyFormatter.parseDecimalInput(intervalInput) }

    val liveMonthly = remember(parsedCost, parsedInterval, intervalUnit, currency) {
        if (parsedCost != null && parsedCost > BigDecimal.ZERO &&
            parsedInterval != null && parsedInterval > BigDecimal.ZERO
        ) {
            AmortizationCalculator.monthlyEquivalent(
                totalCost = parsedCost,
                intervalValue = parsedInterval,
                unit = intervalUnit,
                scale = currency.fractionDigits
            )
        } else {
            null
        }
    }

    val liveMonthsEquivalent = remember(parsedInterval, intervalUnit) {
        if (parsedInterval != null && parsedInterval > BigDecimal.ZERO) {
            AmortizationCalculator.intervalToMonths(parsedInterval, intervalUnit)
        } else {
            null
        }
    }

    val expenseCategories = remember(categories, selectedCategoryId) {
        categories.filter { cat ->
            (!cat.isHidden || cat.id == selectedCategoryId) &&
                (cat.type == CategoryType.EXPENSE || cat.type == CategoryType.BOTH)
        }
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val titleText = when {
                    isEditing && kind == PeriodicKind.SUBSCRIPTION -> "Edit Subscription"
                    isEditing -> "Edit Periodic Expense"
                    kind == PeriodicKind.SUBSCRIPTION -> "New Subscription"
                    else -> "New Periodic Expense"
                }
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (onDelete != null && initialExpense != null) {
                    IconButton(onClick = { onDelete(initialExpense) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete recurring item",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val kinds = listOf(
                    PeriodicKind.PERIODIC to "Periodic Expense",
                    PeriodicKind.SUBSCRIPTION to "Subscription"
                )
                kinds.forEachIndexed { index, (itemKind, label) ->
                    SegmentedButton(
                        selected = kind == itemKind,
                        onClick = {
                            kind = itemKind
                            if (!isEditing && itemKind == PeriodicKind.SUBSCRIPTION && intervalInput.isBlank()) {
                                intervalInput = "1"
                                intervalUnit = RecurrenceUnit.MONTHS
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = kinds.size)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = { Text(if (kind == PeriodicKind.SUBSCRIPTION) "Service name" else "Item name") },
                placeholder = {
                    Text(
                        if (kind == PeriodicKind.SUBSCRIPTION) {
                            "e.g., Spotify, Gym, Cloud Storage"
                        } else {
                            "e.g., Supplements, Car service"
                        }
                    )
                },
                isError = nameError != null,
                supportingText = nameError?.let { err -> { Text(err) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = kind == PeriodicKind.SUBSCRIPTION,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Billing cycle",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf(
                            Triple("Monthly", "1", RecurrenceUnit.MONTHS),
                            Triple("Yearly", "1", RecurrenceUnit.YEARS),
                            Triple("Quarterly", "3", RecurrenceUnit.MONTHS),
                            Triple("Weekly", "1", RecurrenceUnit.WEEKS)
                        )
                        presets.forEach { (presetLabel, valueStr, unit) ->
                            val selected = intervalInput == valueStr && intervalUnit == unit
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    intervalInput = valueStr
                                    intervalUnit = unit
                                    intervalError = null
                                },
                                label = { Text(presetLabel) }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = costInput,
                    onValueChange = {
                        costInput = it
                        costError = null
                    },
                    label = { Text(if (kind == PeriodicKind.SUBSCRIPTION) "Price" else "Total cost") },
                    prefix = { Text(currency.symbol) },
                    isError = costError != null,
                    supportingText = costError?.let { err -> { Text(err) } },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.tabularNumerals(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = intervalInput,
                    onValueChange = {
                        intervalInput = it
                        intervalError = null
                    },
                    label = { Text("Every") },
                    placeholder = { Text(if (kind == PeriodicKind.SUBSCRIPTION) "1" else "3.5") },
                    isError = intervalError != null,
                    supportingText = intervalError?.let { err -> { Text(err) } },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.tabularNumerals(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.weight(0.85f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Recurrence unit",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val units = listOf(
                        RecurrenceUnit.MONTHS to "Months",
                        RecurrenceUnit.WEEKS to "Weeks",
                        RecurrenceUnit.DAYS to "Days",
                        RecurrenceUnit.YEARS to "Years"
                    )
                    units.forEachIndexed { index, (unit, label) ->
                        SegmentedButton(
                            selected = intervalUnit == unit,
                            onClick = { intervalUnit = unit },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = units.size)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = liveMonthly != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                if (liveMonthly != null && liveMonthsEquivalent != null) {
                    val annual = AmortizationCalculator.annualEquivalent(liveMonthly, currency.fractionDigits)
                    Surface(
                        color = obolColors.amortizedContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoMode,
                                    contentDescription = null,
                                    tint = obolColors.onAmortizedContainer
                                )
                                Column {
                                    Text(
                                        text = "Monthly equivalent",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = obolColors.onAmortizedContainer
                                    )
                                    val cycleNote = if (intervalUnit == RecurrenceUnit.DAYS || intervalUnit == RecurrenceUnit.WEEKS) {
                                        val eqMonths = CurrencyFormatter.formatCompactNumber(liveMonthsEquivalent, 2)
                                        "≈ $eqMonths mo (${CurrencyFormatter.format(annual, currency)}/yr)"
                                    } else {
                                        "${CurrencyFormatter.format(annual, currency)}/yr"
                                    }
                                    Text(
                                        text = cycleNote,
                                        style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                                        color = obolColors.onAmortizedContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            Text(
                                text = "${CurrencyFormatter.format(liveMonthly, currency)}/mo",
                                style = MaterialTheme.typography.titleLarge.tabularNumerals(),
                                fontWeight = FontWeight.SemiBold,
                                color = obolColors.onAmortizedContainer
                            )
                        }
                    }
                }
            }

            if (complexityMode == ComplexityMode.DETAILED) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategoryId == null,
                            onClick = { selectedCategoryId = null },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Label,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Uncategorized") }
                        )
                        expenseCategories.forEach { category ->
                            FilterChip(
                                selected = selectedCategoryId == category.id,
                                onClick = { selectedCategoryId = category.id },
                                leadingIcon = {
                                    Icon(
                                        imageVector = CategoryIcons.resolve(category.iconKey),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(category.name) }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Anchor / last purchase date",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = { showDatePicker = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(startDate.format(dateFormatter)) }
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Include in monthly budget",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Pause anytime without deleting this schedule",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it }
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Notes (optional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        nameError = "Enter an item name"
                        return@Button
                    }
                    if (parsedCost == null || parsedCost <= BigDecimal.ZERO) {
                        costError = "Enter a valid cost"
                        return@Button
                    }
                    if (parsedInterval == null || parsedInterval <= BigDecimal.ZERO) {
                        intervalError = "Must be > 0"
                        return@Button
                    }
                    val resolvedCategoryId = if (complexityMode == ComplexityMode.DETAILED) {
                        selectedCategoryId
                    } else {
                        initialExpense?.categoryId
                    }
                    val item = PeriodicExpense(
                        id = initialExpense?.id ?: 0L,
                        name = trimmedName,
                        totalCost = parsedCost,
                        intervalValue = parsedInterval,
                        intervalUnit = intervalUnit,
                        categoryId = resolvedCategoryId,
                        startDate = startDate,
                        note = note.trim(),
                        isActive = isActive,
                        kind = kind,
                        createdAtEpochMillis = initialExpense?.createdAtEpochMillis ?: System.currentTimeMillis()
                    )
                    onSave(item)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                val saveLabel = when {
                    isEditing && kind == PeriodicKind.SUBSCRIPTION -> "Update Subscription"
                    isEditing -> "Update Periodic Expense"
                    kind == PeriodicKind.SUBSCRIPTION -> "Save Subscription"
                    else -> "Save Periodic Expense"
                }
                Text(saveLabel)
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(startDate) {
            startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            startDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
