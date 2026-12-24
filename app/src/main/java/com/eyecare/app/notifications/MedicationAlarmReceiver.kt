package com.eyecare.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import com.eyecare.app.EyeCareApplication
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.TreatmentStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MedicationAlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "MedicationAlarmReceiver"
        private const val WAKELOCK_TAG = "EyeCare:MedicationAlarmWakeLock"
        private const val WAKELOCK_TIMEOUT_MS = 15_000L
    }

    override fun onReceive(context: Context, intent: Intent) {
        val isTest = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_TEST, false)
        val doseId = intent.getStringExtra(NotificationHelper.EXTRA_DOSE_ID)
        if (!isTest && doseId == null) return
        val isSnooze = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_SNOOZE, false)

        val app = context.applicationContext as EyeCareApplication
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKELOCK_TAG).apply {
            setReferenceCounted(false)
            acquire(WAKELOCK_TIMEOUT_MS)
        }
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = app.container
                if (isTest) {
                    Log.d(TAG, "Test alarm received; showing verification notification.")
                    container.notificationHelper.showTestReminderNotification(isFromAlarm = true)
                    return@launch
                }

                val safeDoseId = doseId ?: return@launch
                val settings = container.settingsRepository.settings.first()
                if (!settings.remindersEnabled) {
                    Log.d(TAG, "Skipping alarm for dose=$safeDoseId: reminders disabled.")
                    return@launch
                }

                val dose = container.medicationRepository.getDoseById(safeDoseId)
                if (dose == null) {
                    Log.d(TAG, "Skipping alarm for dose=$safeDoseId: dose not found.")
                    return@launch
                }
                if (dose.status != DoseStatus.UPCOMING) {
                    Log.d(TAG, "Skipping alarm for dose=$safeDoseId: status=${dose.status}.")
                    return@launch
                }
                if (dose.medicationIsArchived || dose.medicationStatus != TreatmentStatus.ACTIVE) {
                    Log.d(TAG, "Skipping alarm for dose=$safeDoseId: medication archived or inactive.")
                    return@launch
                }

                if (!container.alarmScheduler.shouldNotifyAndRecord(safeDoseId, isSnooze)) {
                    Log.d(TAG, "Skipping duplicate notification for dose=$safeDoseId.")
                    return@launch
                }

                container.notificationHelper.showDoseReminderNotification(
                    dose = dose,
                    snoozeMinutes = settings.snoozeMinutes,
                    use24HourTime = settings.use24HourTime,
                    vibrationEnabled = settings.notificationVibration,
                    isSnooze = isSnooze
                )
            } finally {
                if (wakeLock.isHeld) {
                    runCatching { wakeLock.release() }
                }
                pendingResult.finish()
            }
        }
    }
}
