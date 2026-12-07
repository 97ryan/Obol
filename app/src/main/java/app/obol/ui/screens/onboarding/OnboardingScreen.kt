package app.obol.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.obol.domain.math.CurrencyCatalog
import app.obol.domain.math.CurrencyFormatter
import app.obol.domain.model.ComplexityMode
import app.obol.domain.repository.PreferencesRepository
import app.obol.ui.components.CurrencyPickerDialog
import app.obol.ui.components.ObolCoinMark
import app.obol.ui.theme.tabularNumerals
import kotlinx.coroutines.launch
import java.math.BigDecimal

@Composable
fun OnboardingScreen(
    initialCurrencyCode: String,
    preferencesRepository: PreferencesRepository,
    onCompleted: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var currencyCode by remember(initialCurrencyCode) { mutableStateOf(initialCurrencyCode) }
    var complexityMode by remember { mutableStateOf(ComplexityMode.SIMPLE) }
    val selectedCurrency = remember(currencyCode) { CurrencyCatalog.findByCode(currencyCode) }
    var budgetInput by remember(selectedCurrency.code) {
        mutableStateOf(if (selectedCurrency.fractionDigits == 0) "250000" else "2500")
    }
    var budgetError by remember { mutableStateOf<String?>(null) }
    var showCurrencyPicker by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (step > 0) {
                        IconButton(onClick = { step -= 1 }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                    Text(
                        text = "Step ${step + 1} of 3",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.size(48.dp))
                }
                LinearProgressIndicator(
                    progress = { (step + 1) / 3f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    strokeCap = StrokeCap.Round
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState > initialState
                        val slideIn = slideInHorizontally { width -> if (forward) width / 3 else -width / 3 }
                        val slideOut = slideOutHorizontally { width -> if (forward) -width / 3 else width / 3 }
                        (slideIn + fadeIn()) togetherWith (slideOut + fadeOut())
                    },
                    label = "OnboardingStep"
                ) { currentStep ->
                    when (currentStep) {
                        0 -> WelcomeCurrencyStep(
                            currencyCode = currencyCode,
                            onOpenCurrencyPicker = { showCurrencyPicker = true }
                        )
                        1 -> ModeSelectionStep(
                            selectedMode = complexityMode,
                            onSelectMode = { complexityMode = it }
                        )
                        else -> BudgetTargetStep(
                            currencyCode = currencyCode,
                            budgetInput = budgetInput,
                            budgetError = budgetError,
                            onBudgetChange = {
                                budgetInput = it
                                budgetError = null
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step < 2) {
                    Button(
                        onClick = { step += 1 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Continue")
                    }
                } else {
                    TextButton(
                        onClick = {
                            scope.launch {
                                preferencesRepository.completeOnboarding(
                                    currencyCode = currencyCode,
                                    complexityMode = complexityMode,
                                    monthlyBudgetCap = BigDecimal.ZERO
                                )
                                onCompleted()
                            }
                        }
                    ) {
                        Text("Skip target")
                    }
                    Button(
                        onClick = {
                            val parsed = CurrencyFormatter.parseDecimalInput(budgetInput)
                            if (parsed == null) {
                                budgetError = "Enter a valid amount"
                            } else {
                                scope.launch {
                                    preferencesRepository.completeOnboarding(
                                        currencyCode = currencyCode,
                                        complexityMode = complexityMode,
                                        monthlyBudgetCap = parsed
                                    )
                                    onCompleted()
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Text("Start Budgeting")
                    }
                }
            }
        }
    }

    if (showCurrencyPicker) {
        CurrencyPickerDialog(
            selectedCode = currencyCode,
            onSelect = { spec ->
                currencyCode = spec.code
                budgetInput = if (spec.fractionDigits == 0) "250000" else "2500"
                showCurrencyPicker = false
            },
            onDismiss = { showCurrencyPicker = false }
        )
    }
}

@Composable
private fun WelcomeCurrencyStep(
    currencyCode: String,
    onOpenCurrencyPicker: () -> Unit
) {
    val currency = remember(currencyCode) { CurrencyCatalog.findByCode(currencyCode) }

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        ObolCoinMark(size = 56.dp, tint = MaterialTheme.colorScheme.primary)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Welcome to Obol",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "A calm, minimalist budget built for clarity. Everything stays locally on your device.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "100% Offline & GPLv3 Open Source",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Zero internet permission, zero trackers, and portable JSON/CSV backups anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Primary Currency",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenCurrencyPicker)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = currency.symbol.trim(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "${currency.code} · ${currency.displayName}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tap to change currency",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeSelectionStep(
    selectedMode: ComplexityMode,
    onSelectMode: (ComplexityMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Choose your budgeting style",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Switch between modes anytime in Settings or Overview. Your data is always preserved—uncategorized items cleanly group under Uncategorized.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ModeOptionCard(
            title = "Simple Mode (Cashflow)",
            subtitle = "Zero-friction In & Out tracking. Log amount, note, and date alongside recurring amortized bills.",
            icon = Icons.Rounded.SwapHoriz,
            selected = selectedMode == ComplexityMode.SIMPLE,
            onClick = { onSelectMode(ComplexityMode.SIMPLE) }
        )

        ModeOptionCard(
            title = "Detailed Mode (Categorized)",
            subtitle = "Full breakdown across Home, Food, Transport, Supplements, Subscriptions, and custom categories.",
            icon = Icons.Rounded.Category,
            selected = selectedMode == ComplexityMode.DETAILED,
            onClick = { onSelectMode(ComplexityMode.DETAILED) }
        )
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BudgetTargetStep(
    currencyCode: String,
    budgetInput: String,
    budgetError: String?,
    onBudgetChange: (String) -> Unit
) {
    val currency = remember(currencyCode) { CurrencyCatalog.findByCode(currencyCode) }
    val presets = remember(currency) {
        if (currency.fractionDigits == 0) {
            listOf("150000", "250000", "350000", "500000")
        } else {
            listOf("1500", "2500", "3500", "5000")
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Set a monthly target",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Your monthly budget cap helps pace both one-off purchases and recurring amortized bills.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedTextField(
            value = budgetInput,
            onValueChange = onBudgetChange,
            label = { Text("Monthly target (${currency.code})") },
            prefix = { Text(currency.symbol) },
            isError = budgetError != null,
            supportingText = budgetError?.let { err -> { Text(err) } },
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineMedium.tabularNumerals(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                val amount = BigDecimal(preset)
                val isSelected = CurrencyFormatter.parseDecimalInput(budgetInput)?.compareTo(amount) == 0
                FilterChip(
                    selected = isSelected,
                    onClick = { onBudgetChange(preset) },
                    label = {
                        Text(
                            text = CurrencyFormatter.format(amount, currency),
                            style = MaterialTheme.typography.labelLarge.tabularNumerals()
                        )
                    }
                )
            }
        }
    }
}
