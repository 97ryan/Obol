package app.obol.ui.components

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
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.obol.domain.math.CurrencyFormatter
import app.obol.domain.model.Category
import app.obol.domain.model.CategoryType
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import app.obol.ui.icons.CategoryIcons
import app.obol.ui.theme.tabularNumerals
import kotlinx.coroutines.delay
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionSheet(
    initialTransaction: Transaction?,
    defaultDate: LocalDate,
    currency: CurrencySpec,
    complexityMode: ComplexityMode,
    categories: List<Category>,
    onSave: (Transaction) -> Unit,
    onDelete: ((Transaction) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialTransaction != null
    val amountFocusRequester = remember { FocusRequester() }

    LaunchedEffect(initialTransaction) {
        if (initialTransaction == null) {
            delay(180)
            runCatching { amountFocusRequester.requestFocus() }
        }
    }

    var type by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.type ?: TransactionType.EXPENSE)
    }
    var amountInput by remember(initialTransaction) {
        mutableStateOf(
            initialTransaction?.amount?.let {
                CurrencyFormatter.formatCompactNumber(it, currency.fractionDigits)
            } ?: ""
        )
    }
    var selectedCategoryId by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.categoryId)
    }
    var note by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.note ?: "")
    }
    var selectedDate by remember(initialTransaction, defaultDate) {
        mutableStateOf(initialTransaction?.date ?: defaultDate)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf<String?>(null) }

    val availableCategories = remember(categories, type, selectedCategoryId) {
        val wantedType = if (type == TransactionType.EXPENSE) CategoryType.EXPENSE else CategoryType.INCOME
        categories.filter { cat ->
            (!cat.isHidden || cat.id == selectedCategoryId) &&
                (cat.type == wantedType || cat.type == CategoryType.BOTH)
        }
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()) }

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
                    text = if (isEditing) "Edit Entry" else "New Entry",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (onDelete != null && initialTransaction != null) {
                    IconButton(onClick = { onDelete(initialTransaction) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete entry",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(TransactionType.EXPENSE to "Expense", TransactionType.INCOME to "Income")
                options.forEachIndexed { index, (txType, label) ->
                    SegmentedButton(
                        selected = type == txType,
                        onClick = {
                            type = txType
                            // Clear category if incompatible with new type
                            val cat = categories.firstOrNull { it.id == selectedCategoryId }
                            val expectedCatType = if (txType == TransactionType.EXPENSE) CategoryType.EXPENSE else CategoryType.INCOME
                            if (cat != null && cat.type != CategoryType.BOTH && cat.type != expectedCatType) {
                                selectedCategoryId = null
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size)
                    ) {
                        Text(label)
                    }
                }
            }

            OutlinedTextField(
                value = amountInput,
                onValueChange = {
                    amountInput = it
                    amountError = null
                },
                label = { Text("Amount (${currency.code})") },
                prefix = { Text(currency.symbol) },
                isError = amountError != null,
                supportingText = amountError?.let { err -> { Text(err) } },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineMedium.tabularNumerals(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(amountFocusRequester)
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                placeholder = { Text(if (type == TransactionType.EXPENSE) "e.g., Groceries, Coffee" else "e.g., Paycheck, Refund") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Date",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val today = LocalDate.now()
                val yesterday = today.minusDays(1)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedDate == today,
                        onClick = { selectedDate = today },
                        label = { Text("Today") }
                    )
                    FilterChip(
                        selected = selectedDate == yesterday,
                        onClick = { selectedDate = yesterday },
                        label = { Text("Yesterday") }
                    )
                    FilterChip(
                        selected = selectedDate != today && selectedDate != yesterday,
                        onClick = { showDatePicker = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(selectedDate.format(dateFormatter)) }
                    )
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
                        availableCategories.forEach { category ->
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

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val parsed = CurrencyFormatter.parseDecimalInput(amountInput)
                    if (parsed == null || parsed <= BigDecimal.ZERO) {
                        amountError = "Enter an amount greater than 0"
                        return@Button
                    }
                    val resolvedCategoryId = if (complexityMode == ComplexityMode.DETAILED) {
                        selectedCategoryId
                    } else {
                        // Preserve existing categoryId if editing an already-categorized item in Simple Mode
                        initialTransaction?.categoryId
                    }
                    val item = Transaction(
                        id = initialTransaction?.id ?: 0L,
                        amount = parsed,
                        type = type,
                        categoryId = resolvedCategoryId,
                        note = note.trim(),
                        date = selectedDate,
                        createdAtEpochMillis = initialTransaction?.createdAtEpochMillis ?: System.currentTimeMillis()
                    )
                    onSave(item)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (isEditing) "Update Entry" else "Save Entry")
            }
        }
    }

    if (showDatePicker) {
        val today = remember { LocalDate.now() }
        val todayEndUtcMillis = remember(today) {
            today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() - 1
        }
        val initialMillis = remember(selectedDate) {
            selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= todayEndUtcMillis

                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = Instant.ofEpochMilli(millis)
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
