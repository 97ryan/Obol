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
import androidx.compose.material.icons.rounded.Close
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
import app.obol.domain.model.RecurrenceUnit
import app.obol.domain.model.RecurringBillingMode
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
    recurringBillingMode: RecurringBillingMode = RecurringBillingMode.BILLED_MONTHS_ONLY,
    onSave: (PeriodicExpense) -> Unit,
    onDelete: ((PeriodicExpense) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialExpense != null
    val obolColors = LocalObolColors.current

    var name by remember(initialExpense) { mutableStateOf(initialExpense?.name ?: "") }
    var costInput by remember(initialExpense) {
        mutableStateOf(
            initialExpense?.totalCost?.let {
                CurrencyFormatter.formatCompactNumber(it, currency.fractionDigits)
            } ?: ""
        )
    }
    var intervalInput by remember(initialExpense) {
        mutableStateOf(
            initialExpense?.intervalValue?.let {
                CurrencyFormatter.formatCompactNumber(it, 2)
            } ?: ""
        )
    }
    var intervalUnit by remember(initialExpense) {
        mutableStateOf(initialExpense?.intervalUnit ?: RecurrenceUnit.MONTHS)
    }
    var selectedCategoryId by remember(initialExpense) {
        mutableStateOf(initialExpense?.categoryId)
    }
    var startDate by remember(initialExpense) {
        mutableStateOf<LocalDate?>(initialExpense?.startDate)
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

    val draftExpense = remember(parsedCost, parsedInterval, intervalUnit, startDate) {
        if (parsedCost != null && parsedCost > BigDecimal.ZERO &&
            parsedInterval != null && parsedInterval > BigDecimal.ZERO
        ) {
            PeriodicExpense(
                name = "",
                totalCost = parsedCost,
                intervalValue = parsedInterval,
                intervalUnit = intervalUnit,
                startDate = startDate
            )
        } else {
            null
        }
    }

    val liveMonthly = remember(draftExpense, currency) {
        draftExpense?.let { AmortizationCalculator.monthlyEquivalent(it, currency.fractionDigits) }
    }

    val liveMonthsEquivalent = remember(parsedInterval, intervalUnit) {
        if (parsedInterval != null && parsedInterval > BigDecimal.ZERO) {
            AmortizationCalculator.intervalToMonths(parsedInterval, intervalUnit)
        } else {
            null
        }
    }

    val liveRenewal = remember(draftExpense) {
        draftExpense?.let { AmortizationCalculator.renewalInfo(it, LocalDate.now()) }
    }

    val upcomingChargeMonths = remember(draftExpense) {
        draftExpense?.let { AmortizationCalculator.upcomingBillingDates(it, LocalDate.now(), count = 2) }.orEmpty()
    }

    val expenseCategories = remember(categories, selectedCategoryId) {
        categories.filter { cat ->
            (!cat.isHidden || cat.id == selectedCategoryId) &&
                (cat.type == CategoryType.EXPENSE || cat.type == CategoryType.BOTH)
        }
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }
    val monthYearFormatter = remember { DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault()) }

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
                Text(
                    text = if (isEditing) "Edit Recurring Expense" else "New Recurring Expense",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (onDelete != null && initialExpense != null) {
                    IconButton(onClick = { onDelete(initialExpense) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete recurring expense",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = { Text("Item name") },
                placeholder = { Text("e.g., Streaming, Supplements, Car service") },
                isError = nameError != null,
                supportingText = nameError?.let { err -> { Text(err) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )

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
                    label = { Text("Total cost") },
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
                    placeholder = { Text("3.5") },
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
                    text = "Quick cycle",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val presets = remember {
                    listOf(
                        Triple("Monthly", "1", RecurrenceUnit.MONTHS),
                        Triple("Quarterly", "3", RecurrenceUnit.MONTHS),
                        Triple("Every 6 mo", "6", RecurrenceUnit.MONTHS),
                        Triple("Yearly", "1", RecurrenceUnit.YEARS),
                        Triple("Biweekly", "2", RecurrenceUnit.WEEKS)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { (label, presetValue, presetUnit) ->
                        val matchesValue = parsedInterval?.compareTo(BigDecimal(presetValue)) == 0
                        val selected = matchesValue && intervalUnit == presetUnit
                        FilterChip(
                            selected = selected,
                            onClick = {
                                intervalInput = presetValue
                                intervalUnit = presetUnit
                                intervalError = null
                            },
                            label = { Text(label) }
                        )
                    }
                }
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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Billing / renewal date (optional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activeDate = startDate
                    if (activeDate == null) {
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
                            label = { Text("Set date") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { startDate = LocalDate.now() },
                            label = { Text("Today") }
                        )
                    } else {
                        FilterChip(
                            selected = true,
                            onClick = { showDatePicker = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(activeDate.format(dateFormatter)) }
                        )
                        IconButton(onClick = { startDate = null }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear date",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = draftExpense != null && liveMonthly != null && liveMonthsEquivalent != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                if (draftExpense != null && liveMonthly != null && liveMonthsEquivalent != null) {
                    val annual = AmortizationCalculator.annualEquivalent(liveMonthly, currency.fractionDigits)
                    val isExactMonthly = AmortizationCalculator.isExactMonthlyCycle(draftExpense)
                    val isBilledOnly = recurringBillingMode == RecurringBillingMode.BILLED_MONTHS_ONLY

                    val previewTitle: String
                    val previewSubtitle: String
                    val previewDetail: String?
                    val previewValue: String
                    val previewValueCaption: String?

                    if (isBilledOnly) {
                        when {
                            isExactMonthly -> {
                                previewTitle = "Monthly bill"
                                previewSubtitle = "${CurrencyFormatter.format(annual, currency)}/yr · Hits every month"
                                previewDetail = liveRenewal?.let { renewal ->
                                    if (renewal.isFutureStart) {
                                        "Starts ${renewal.nextDate.format(dateFormatter)}"
                                    } else {
                                        "Next renewal: ${renewal.nextDate.format(dateFormatter)}"
                                    }
                                }
                                previewValue = "${CurrencyFormatter.format(draftExpense.totalCost, currency)}/mo"
                                previewValueCaption = null
                            }
                            startDate != null -> {
                                previewTitle = "Billed months only"
                                previewSubtitle = "Avg ${CurrencyFormatter.format(liveMonthly, currency)}/mo (${CurrencyFormatter.format(annual, currency)}/yr)"
                                previewDetail = if (upcomingChargeMonths.isNotEmpty()) {
                                    "Charges in ${upcomingChargeMonths.joinToString(", ") { it.format(monthYearFormatter) }}"
                                } else {
                                    null
                                }
                                previewValue = CurrencyFormatter.format(draftExpense.totalCost, currency)
                                previewValueCaption = "per bill"
                            }
                            else -> {
                                previewTitle = "No date · auto-smoothed"
                                previewSubtitle = "${CurrencyFormatter.format(annual, currency)}/yr · Set a date to bill only on renewal months"
                                previewDetail = null
                                previewValue = "${CurrencyFormatter.format(liveMonthly, currency)}/mo"
                                previewValueCaption = null
                            }
                        }
                    } else {
                        previewTitle = "Monthly equivalent"
                        previewSubtitle = if (intervalUnit == RecurrenceUnit.DAYS || intervalUnit == RecurrenceUnit.WEEKS) {
                            val eqMonths = CurrencyFormatter.formatCompactNumber(liveMonthsEquivalent, 2)
                            "≈ $eqMonths mo (${CurrencyFormatter.format(annual, currency)}/yr)"
                        } else {
                            "${CurrencyFormatter.format(annual, currency)}/yr"
                        }
                        previewDetail = liveRenewal?.let { renewal ->
                            if (renewal.isFutureStart) {
                                "Starts ${renewal.nextDate.format(dateFormatter)}"
                            } else {
                                "Next renewal: ${renewal.nextDate.format(dateFormatter)}"
                            }
                        }
                        previewValue = "${CurrencyFormatter.format(liveMonthly, currency)}/mo"
                        previewValueCaption = null
                    }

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
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = previewTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = obolColors.onAmortizedContainer
                                    )
                                    Text(
                                        text = previewSubtitle,
                                        style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                                        color = obolColors.onAmortizedContainer.copy(alpha = 0.8f)
                                    )
                                    previewDetail?.let { detailLine ->
                                        Text(
                                            text = detailLine,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = obolColors.onAmortizedContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = previewValue,
                                    style = MaterialTheme.typography.titleLarge.tabularNumerals(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = obolColors.onAmortizedContainer
                                )
                                previewValueCaption?.let { caption ->
                                    Text(
                                        text = caption,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = obolColors.onAmortizedContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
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
                        createdAtEpochMillis = initialExpense?.createdAtEpochMillis ?: System.currentTimeMillis()
                    )
                    onSave(item)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (isEditing) "Update Recurring Expense" else "Save Recurring Expense")
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(startDate) {
            (startDate ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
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
