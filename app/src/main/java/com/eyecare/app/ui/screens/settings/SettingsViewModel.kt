package com.eyecare.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eyecare.app.di.AppContainer
import com.eyecare.app.domain.model.AppLanguage
import com.eyecare.app.domain.model.AppSettings
import com.eyecare.app.domain.model.AppTheme
import com.eyecare.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val container: AppContainer
) : ViewModel() {

    val settings: StateFlow<AppSettings> = container.settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            container.settingsRepository.setThemeMode(mode)
        }
    }

    fun setAppTheme(theme: AppTheme) {
        viewModelScope.launch {
            container.settingsRepository.setAppTheme(theme)
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            container.settingsRepository.setAppLanguage(language)
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setRemindersEnabled(enabled)
            container.rescheduleAllAlarms()
        }
    }

    fun setSnoozeMinutes(minutes: Int) {
        viewModelScope.launch {
            container.settingsRepository.setSnoozeMinutes(minutes)
        }
    }

    fun setMissedGraceMinutes(minutes: Int) {
        viewModelScope.launch {
            container.settingsRepository.setMissedGraceMinutes(minutes)
            container.runMaintenanceAndReschedule()
        }
    }

    fun setUse24HourTime(use24Hour: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setUse24HourTime(use24Hour)
        }
    }

    fun setNotificationVibration(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setNotificationVibration(enabled)
        }
    }

    fun rescheduleRemindersNow() {
        viewModelScope.launch {
            container.runMaintenanceAndReschedule()
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            container.medicationRepository.clearAllHistory()
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            container.medicationRepository.clearAllData()
        }
    }

    class Factory(
        private val container: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(container) as T
        }
    }
}
