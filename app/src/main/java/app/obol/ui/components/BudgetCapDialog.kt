package app.obol.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.obol.domain.math.CurrencyFormatter
import app.obol.domain.model.CurrencySpec
import app.obol.ui.theme.tabularNumerals
import java.math.BigDecimal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetCapDialog(
    currentCap: BigDecimal,
    currency: CurrencySpec,
    onSave: (BigDecimal) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember(currentCap) {
        mutableStateOf(
            if (currentCap > BigDecimal.ZERO) {
                CurrencyFormatter.formatCompactNumber(currentCap, currency.fractionDigits)
            } else {
                ""
            }
        )
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val presets = remember(currency) {
        if (currency.fractionDigits == 0) {
            listOf("150000", "250000", "350000", "500000")
        } else {
            listOf("1500", "2500", "3500", "5000")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Monthly Budget Target",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Set a calm monthly spending ceiling. Periodic amortized costs are factored automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        errorMessage = null
                    },
                    label = { Text("Monthly target (${currency.code})") },
                    prefix = { Text(currency.symbol) },
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.tabularNumerals(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val amount = BigDecimal(preset)
                        val selected = CurrencyFormatter.parseDecimalInput(input)?.compareTo(amount) == 0
                        FilterChip(
                            selected = selected,
                            onClick = {
                                input = preset
                                errorMessage = null
                            },
                            label = {
                                Text(
                                    text = CurrencyFormatter.format(amount, currency),
                                    style = MaterialTheme.typography.labelMedium.tabularNumerals()
                                )
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = CurrencyFormatter.parseDecimalInput(input)
                    if (parsed == null) {
                        errorMessage = "Enter a valid non-negative amount"
                    } else {
                        onSave(parsed)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
