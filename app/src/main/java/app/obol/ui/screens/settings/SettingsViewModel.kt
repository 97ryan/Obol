package app.obol.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.data.portability.DataPortabilityManager
import app.obol.data.portability.ImportMode
import app.obol.domain.math.CurrencyCatalog
import app.obol.domain.model.AccentPalette
import app.obol.domain.model.ComplexityMode
import app.obol.domain.model.CurrencySpec
import app.obol.domain.model.RecurringBillingMode
import app.obol.domain.model.ThemeMode
import app.obol.domain.model.UserPreferences
import app.obol.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val currency: CurrencySpec = CurrencyCatalog.findByCode("USD")
)

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val portabilityManager: DataPortabilityManager
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = preferencesRepository.userPreferences
        .map { prefs ->
            SettingsUiState(
                preferences = prefs,
                currency = CurrencyCatalog.findByCode(prefs.currencyCode)
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState()
        )

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun setMonthlyBudgetCap(cap: BigDecimal) {
        viewModelScope.launch {
            preferencesRepository.setMonthlyBudgetCap(cap)
        }
    }

    fun setComplexityMode(mode: ComplexityMode) {
        viewModelScope.launch {
            preferencesRepository.setComplexityMode(mode)
        }
    }

    fun setCurrencyCode(code: String) {
        viewModelScope.launch {
            preferencesRepository.setCurrencyCode(code)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setAmoledBlack(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAmoledBlack(enabled)
        }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch {
            preferencesRepository.setAccentPalette(palette)
        }
    }

    fun setRecurringBillingMode(mode: RecurringBillingMode) {
        viewModelScope.launch {
            preferencesRepository.setRecurringBillingMode(mode)
        }
    }

    fun exportJson(uri: Uri) {
        viewModelScope.launch {
            portabilityManager.exportToJsonUri(uri)
                .onSuccess { summary ->
                    _messages.emit(
                        "Exported ${summary.transactionCount} entries and ${summary.periodicCount} recurring items to JSON"
                    )
                }
                .onFailure { err ->
                    _messages.emit("JSON export failed: ${err.localizedMessage ?: "unknown error"}")
                }
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            portabilityManager.exportToCsvUri(uri)
                .onSuccess { summary ->
                    _messages.emit(
                        "Exported ${summary.transactionCount} entries and ${summary.periodicCount} recurring items to CSV"
                    )
                }
                .onFailure { err ->
                    _messages.emit("CSV export failed: ${err.localizedMessage ?: "unknown error"}")
                }
        }
    }

    fun importJson(uri: Uri, mode: ImportMode) {
        viewModelScope.launch {
            portabilityManager.importFromJsonUri(uri, mode)
                .onSuccess { summary ->
                    val skippedNote = if (summary.skippedRows > 0) " (${summary.skippedRows} skipped)" else ""
                    _messages.emit(
                        "Imported ${summary.transactionCount} entries & ${summary.periodicCount} recurring items$skippedNote"
                    )
                }
                .onFailure { err ->
                    _messages.emit("JSON import failed: ${err.localizedMessage ?: "invalid format"}")
                }
        }
    }

    fun importCsv(uri: Uri, mode: ImportMode) {
        viewModelScope.launch {
            portabilityManager.importFromCsvUri(uri, mode)
                .onSuccess { summary ->
                    val skippedNote = if (summary.skippedRows > 0) " (${summary.skippedRows} skipped)" else ""
                    _messages.emit(
                        "Imported ${summary.transactionCount} entries & ${summary.periodicCount} recurring items$skippedNote"
                    )
                }
                .onFailure { err ->
                    _messages.emit("CSV import failed: ${err.localizedMessage ?: "invalid format"}")
                }
        }
    }
}
