package com.eyecare.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.eyecare.app.domain.model.AppLanguage
import com.eyecare.app.domain.model.AppSettings
import com.eyecare.app.domain.model.AppTheme
import com.eyecare.app.domain.model.ThemeMode
import com.eyecare.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.eyeCareDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "eyecare_settings"
)

class SettingsDataStore(
    private val context: Context
) : SettingsRepository {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_THEME = stringPreferencesKey("app_theme")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val SNOOZE_MINUTES = intPreferencesKey("snooze_minutes")
        val MISSED_GRACE_MINUTES = intPreferencesKey("missed_grace_minutes")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val NOTIFICATION_VIBRATION = booleanPreferencesKey("notification_vibration")
    }

    override val settings: Flow<AppSettings> = context.eyeCareDataStore.data.map { prefs ->
        val mode = prefs[Keys.THEME_MODE]?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()
        } ?: ThemeMode.SYSTEM
        val appTheme = prefs[Keys.APP_THEME]?.let { raw ->
            runCatching { AppTheme.valueOf(raw) }.getOrNull()
        } ?: AppTheme.OCEAN_TEAL
        val lang = prefs[Keys.APP_LANGUAGE]?.let { code ->
            AppLanguage.fromCode(code)
        } ?: AppLanguage.SYSTEM
        AppSettings(
            themeMode = mode,
            appTheme = appTheme,
            appLanguage = lang,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            snoozeMinutes = prefs[Keys.SNOOZE_MINUTES] ?: 10,
            missedGraceMinutes = prefs[Keys.MISSED_GRACE_MINUTES] ?: 60,
            use24HourTime = prefs[Keys.USE_24_HOUR] ?: false,
            notificationVibration = prefs[Keys.NOTIFICATION_VIBRATION] ?: true
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.eyeCareDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setAppTheme(theme: AppTheme) {
        context.eyeCareDataStore.edit { it[Keys.APP_THEME] = theme.name }
    }

    override suspend fun setAppLanguage(language: AppLanguage) {
        context.eyeCareDataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
    }

    override suspend fun setRemindersEnabled(enabled: Boolean) {
        context.eyeCareDataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    override suspend fun setSnoozeMinutes(minutes: Int) {
        context.eyeCareDataStore.edit { it[Keys.SNOOZE_MINUTES] = minutes.coerceIn(1, 120) }
    }

    override suspend fun setMissedGraceMinutes(minutes: Int) {
        context.eyeCareDataStore.edit { it[Keys.MISSED_GRACE_MINUTES] = minutes.coerceIn(5, 720) }
    }

    override suspend fun setUse24HourTime(use24Hour: Boolean) {
        context.eyeCareDataStore.edit { it[Keys.USE_24_HOUR] = use24Hour }
    }

    override suspend fun setNotificationVibration(enabled: Boolean) {
        context.eyeCareDataStore.edit { it[Keys.NOTIFICATION_VIBRATION] = enabled }
    }
}
