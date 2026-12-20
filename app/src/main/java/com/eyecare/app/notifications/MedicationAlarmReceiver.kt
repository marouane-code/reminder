package com.eyecare.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.eyecare.app.EyeCareApplication
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.TreatmentStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MedicationAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val doseId = intent.getStringExtra(NotificationHelper.EXTRA_DOSE_ID) ?: return
        val isSnooze = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_SNOOZE, false)

        val app = context.applicationContext as EyeCareApplication
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = app.container
                val settings = container.settingsRepository.settings.first()
                if (!settings.remindersEnabled) return@launch

                val dose = container.medicationRepository.getDoseById(doseId) ?: return@launch
                if (dose.status != DoseStatus.UPCOMING) return@launch
                if (dose.medicationIsArchived || dose.medicationStatus != TreatmentStatus.ACTIVE) return@launch

                if (!container.alarmScheduler.shouldNotifyAndRecord(doseId, isSnooze)) {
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
                pendingResult.finish()
            }
        }
    }
}
