package app.obol.ui.screens.settings

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.BuildConfig
import app.obol.data.portability.ImportMode
import app.obol.domain.math.CurrencyFormatter
import app.obol.domain.model.AccentPalette
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.RecurringBillingMode
import app.obol.domain.model.ThemeMode
import app.obol.ui.components.BudgetCapDialog
import app.obol.ui.components.CurrencyPickerDialog
import app.obol.ui.components.ObolCoinMark
import app.obol.ui.components.ObolIconBadge
import app.obol.ui.components.ObolScreenHeader
import app.obol.ui.components.SectionHeader
import app.obol.ui.theme.paletteSwatchColor
import app.obol.ui.theme.tabularNumerals
import java.math.BigDecimal
import java.time.LocalDate

private enum class PendingImportFormat {
    JSON,
    CSV
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateToCategories: () -> Unit,
    onNavigateToChangelog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val snackbarHostState = remember { SnackbarHostState() }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Pair<PendingImportFormat, Uri>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportJson(it) }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { viewModel.exportCsv(it) }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { pendingImportUri = PendingImportFormat.JSON to it }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { pendingImportUri = PendingImportFormat.CSV to it }
    }

    val isDarkEffective = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ObolScreenHeader(title = "Settings")
            }

            item {
                SectionHeader(title = "Budget & Mode")
                Spacer(modifier = Modifier.size(6.dp))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Rounded.AccountBalance,
                            title = "Monthly Budget Target",
                            subtitle = if (prefs.monthlyBudgetCap > BigDecimal.ZERO) {
                                CurrencyFormatter.format(prefs.monthlyBudgetCap, state.currency)
                            } else {
                                "Not set"
                            },
                            subtitleTabular = true,
                            onClick = { showBudgetDialog = true }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Payments,
                            title = "Currency",
                            subtitle = "${state.currency.code} (${state.currency.symbol.trim()}) · ${state.currency.displayName}",
                            onClick = { showCurrencyPicker = true }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Complexity Mode",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Switch freely anytime without losing data. Simple entries show as Uncategorized in Detailed Mode.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val modes = listOf(
                                    ComplexityMode.SIMPLE to "Simple (Cashflow)",
                                    ComplexityMode.DETAILED to "Detailed (Categories)"
                                )
                                modes.forEachIndexed { index, (mode, label) ->
                                    SegmentedButton(
                                        selected = prefs.complexityMode == mode,
                                        onClick = { viewModel.setComplexityMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size)
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Recurring Billing",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (prefs.recurringBillingMode == RecurringBillingMode.BILLED_MONTHS_ONLY) {
                                    "Non-monthly renewals hit your budget only in the month they charge. Items without a date automatically smooth across months."
                                } else {
                                    "Non-monthly costs spread evenly across every month as a steady monthly burn."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val billingModes = listOf(
                                    RecurringBillingMode.BILLED_MONTHS_ONLY to "Billed months",
                                    RecurringBillingMode.SPREAD_MONTHLY to "Spread monthly"
                                )
                                billingModes.forEachIndexed { index, (mode, label) ->
                                    SegmentedButton(
                                        selected = prefs.recurringBillingMode == mode,
                                        onClick = { viewModel.setRecurringBillingMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = billingModes.size)
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Category,
                            title = "Manage Categories",
                            subtitle = "Add, edit, hide, or customize Material icons",
                            onClick = onNavigateToCategories
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "Appearance")
                Spacer(modifier = Modifier.size(6.dp))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Theme",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val themes = listOf(
                                    ThemeMode.SYSTEM to "System",
                                    ThemeMode.LIGHT to "Light",
                                    ThemeMode.DARK to "Dark"
                                )
                                themes.forEachIndexed { index, (mode, label) ->
                                    SegmentedButton(
                                        selected = prefs.themeMode == mode,
                                        onClick = { viewModel.setThemeMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = themes.size)
                                    ) {
                                        Text(label)
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = isDarkEffective || prefs.themeMode == ThemeMode.SYSTEM) {
                            Column {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.setAmoledBlack(!prefs.amoledBlack) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "AMOLED Pure Black",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "True #000000 surface in Dark theme",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = prefs.amoledBlack,
                                        onCheckedChange = viewModel::setAmoledBlack
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Accent Palette",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            val availablePalettes = remember {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    AccentPalette.entries.toList()
                                } else {
                                    AccentPalette.entries.filter { it != AccentPalette.DYNAMIC }
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                availablePalettes.forEach { palette ->
                                    val selected = prefs.accentPalette == palette
                                    PaletteChip(
                                        palette = palette,
                                        selected = selected,
                                        onClick = { viewModel.setAccentPalette(palette) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Data Portability")
                Spacer(modifier = Modifier.size(6.dp))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        val stamp = remember { LocalDate.now().toString() }
                        SettingsActionRow(
                            icon = Icons.Rounded.Upload,
                            title = "Export JSON Backup",
                            subtitle = "Full portable backup including categories, recurring schedules & budget",
                            onClick = { exportJsonLauncher.launch("obol-backup-$stamp.json") }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Download,
                            title = "Import JSON Backup",
                            subtitle = "Restore or merge from an Obol JSON export",
                            onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Upload,
                            title = "Export CSV Ledger",
                            subtitle = "Spreadsheet-compatible ledger and recurring schedules",
                            onClick = { exportCsvLauncher.launch("obol-ledger-$stamp.csv") }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Download,
                            title = "Import CSV Ledger",
                            subtitle = "Append or replace records from an Obol CSV file",
                            onClick = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")) }
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "About")
                Spacer(modifier = Modifier.size(6.dp))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Rounded.NewReleases,
                            title = "What's New / Changelog",
                            subtitle = "Release notes for v${BuildConfig.VERSION_NAME}",
                            onClick = onNavigateToChangelog
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ObolCoinMark(size = 34.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Obol v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Licensed under GNU GPLv3 · F-Droid compliant · Zero network permissions",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetDialog) {
        BudgetCapDialog(
            currentCap = prefs.monthlyBudgetCap,
            currency = state.currency,
            onSave = { cap ->
                viewModel.setMonthlyBudgetCap(cap)
                showBudgetDialog = false
            },
            onDismiss = { showBudgetDialog = false }
        )
    }

    if (showCurrencyPicker) {
        CurrencyPickerDialog(
            selectedCode = prefs.currencyCode,
            onSelect = { spec ->
                viewModel.setCurrencyCode(spec.code)
                showCurrencyPicker = false
            },
            onDismiss = { showCurrencyPicker = false }
        )
    }

    pendingImportUri?.let { (format, uri) ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            title = { Text("Import ${format.name} Data") },
            text = {
                Text("Choose whether to merge these records into your existing ledger or replace all current data on this device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (format) {
                            PendingImportFormat.JSON -> viewModel.importJson(uri, ImportMode.MERGE)
                            PendingImportFormat.CSV -> viewModel.importCsv(uri, ImportMode.MERGE)
                        }
                        pendingImportUri = null
                    }
                ) {
                    Text("Merge")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { pendingImportUri = null }) {
                        Text("Cancel")
                    }
                    TextButton(
                        onClick = {
                            when (format) {
                                PendingImportFormat.JSON -> viewModel.importJson(uri, ImportMode.REPLACE)
                                PendingImportFormat.CSV -> viewModel.importCsv(uri, ImportMode.REPLACE)
                            }
                            pendingImportUri = null
                        }
                    ) {
                        Text("Replace All", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    subtitleTabular: Boolean = false
) {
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
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            ObolIconBadge(
                icon = icon,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.primary,
                size = 36.dp,
                iconSize = 18.dp,
                cornerRadius = 10.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = if (subtitleTabular) {
                        MaterialTheme.typography.bodySmall.tabularNumerals()
                    } else {
                        MaterialTheme.typography.bodySmall
                    },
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

@Composable
private fun PaletteChip(
    palette: AccentPalette,
    selected: Boolean,
    onClick: () -> Unit
) {
    val swatchColor = if (palette == AccentPalette.DYNAMIC) {
        MaterialTheme.colorScheme.primary
    } else {
        paletteSwatchColor(palette)
    }
    val checkTint = if (swatchColor.luminance() > 0.5f) Color.Black else Color.White

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(swatchColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = checkTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = palette.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}
