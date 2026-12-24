package com.eyecare.app.domain.repository

import com.eyecare.app.domain.model.AppLanguage
import com.eyecare.app.domain.model.AppSettings
import com.eyecare.app.domain.model.AppTheme
import com.eyecare.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setAppTheme(theme: AppTheme)
    suspend fun setAppLanguage(language: AppLanguage)
    suspend fun setRemindersEnabled(enabled: Boolean)
    suspend fun setSnoozeMinutes(minutes: Int)
    suspend fun setMissedGraceMinutes(minutes: Int)
    suspend fun setUse24HourTime(use24Hour: Boolean)
    suspend fun setNotificationVibration(enabled: Boolean)
}
