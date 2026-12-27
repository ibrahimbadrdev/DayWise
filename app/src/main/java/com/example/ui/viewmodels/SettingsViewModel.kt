package com.example.ui.viewmodels

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.DayWiseDataRepository
import com.example.domain.AppLanguage
import com.example.domain.CurrencyOption
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val hasSyncError: Boolean = false,
    val hasSaveError: Boolean = false
)

class SettingsViewModel(
    private val userId: String,
    private val repository: DayWiseDataRepository,
    initialPreferences: UserPreferences = UserPreferences()
) : ViewModel() {

    private val hasSyncError = MutableStateFlow(false)
    private val hasSaveError = MutableStateFlow(false)

    private val cloudPrefsFlow = repository.observePreferences(userId)
        .catchSyncError("users/$userId/settings/preferences", null, hasSyncError)
        .onEach { remotePrefs ->
            if (remotePrefs != null) {
                repository.ensureLocalPreferencesMirrored(remotePrefs)
            }
        }

    val uiState: StateFlow<SettingsUiState> = combine(
        cloudPrefsFlow,
        hasSyncError,
        hasSaveError
    ) { remotePrefs, syncErr, saveErr ->
        SettingsUiState(
            preferences = remotePrefs ?: initialPreferences,
            hasSyncError = syncErr,
            hasSaveError = saveErr
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(preferences = initialPreferences)
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            val result = repository.updatePreferences(uiState.value.preferences, themeMode = mode)
            if (result.isFailure) hasSaveError.value = true
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            val result = repository.updatePreferences(uiState.value.preferences, language = language)
            if (result.isFailure) hasSaveError.value = true
        }
    }

    fun setCurrency(currency: CurrencyOption) {
        viewModelScope.launch {
            val result = repository.updatePreferences(uiState.value.preferences, currency = currency)
            if (result.isFailure) hasSaveError.value = true
        }
    }

    fun setMonthlyBudget(amount: Double) {
        viewModelScope.launch {
            val result = repository.updatePreferences(uiState.value.preferences, monthlyBudget = amount)
            if (result.isFailure) hasSaveError.value = true
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            val result = repository.resetAllData()
            if (result.isFailure) hasSaveError.value = true
        }
    }

    fun dismissErrors() {
        hasSyncError.value = false
        hasSaveError.value = false
    }
}
