package com.eyecare.app.di

import android.content.Context
import com.eyecare.app.data.local.EyeCareDatabase
import com.eyecare.app.data.media.ImageStorageManager
import com.eyecare.app.data.preferences.SettingsDataStore
import com.eyecare.app.data.repository.MedicationRepositoryImpl
import com.eyecare.app.domain.repository.MedicationRepository
import com.eyecare.app.domain.repository.SettingsRepository
import com.eyecare.app.notifications.AlarmScheduler
import com.eyecare.app.notifications.NotificationHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.LocalDateTime

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val syncMutex = Mutex()

    val database: EyeCareDatabase by lazy { EyeCareDatabase.getInstance(appContext) }
    val imageStorageManager: ImageStorageManager by lazy { ImageStorageManager(appContext) }
    val settingsRepository: SettingsRepository by lazy { SettingsDataStore(appContext) }
    val notificationHelper: NotificationHelper by lazy { NotificationHelper(appContext) }
    val alarmScheduler: AlarmScheduler by lazy { AlarmScheduler(appContext) }

    val medicationRepository: MedicationRepository by lazy {
        MedicationRepositoryImpl(
            database = database,
            imageStorageManager = imageStorageManager,
            onReminderSyncRequested = { rescheduleAllAlarms() }
        )
    }

    suspend fun rescheduleAllAlarms() {
        syncMutex.withLock {
            val settings = settingsRepository.settings.first()
            val upcoming = medicationRepository.getUpcomingDosesAfter(
                LocalDateTime.now().minusSeconds(15)
            )
            alarmScheduler.rescheduleAll(upcoming, settings.remindersEnabled)
        }
    }

    suspend fun runMaintenanceAndReschedule() {
        val settings = settingsRepository.settings.first()
        medicationRepository.performMaintenance(
            today = LocalDate.now(),
            missedGraceMinutes = settings.missedGraceMinutes
        )
        rescheduleAllAlarms()
    }
}
