package com.eyecare.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.eyecare.app.EyeCareApplication
import com.eyecare.app.domain.model.DoseStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class DoseActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val doseId = intent.getStringExtra(NotificationHelper.EXTRA_DOSE_ID) ?: return
        val medicationId = intent.getStringExtra(NotificationHelper.EXTRA_MEDICATION_ID).orEmpty()

        val app = context.applicationContext as EyeCareApplication
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = app.container
                when (action) {
                    NotificationHelper.ACTION_MARK_TAKEN -> {
                        container.medicationRepository.updateDoseStatus(
                            doseId = doseId,
                            status = DoseStatus.TAKEN,
                            completionDateTime = LocalDateTime.now()
                        )
                        container.notificationHelper.cancelNotificationForDose(doseId)
                        container.alarmScheduler.cancelSnooze(doseId, medicationId)
                    }

                    NotificationHelper.ACTION_SKIP -> {
                        container.medicationRepository.updateDoseStatus(
                            doseId = doseId,
                            status = DoseStatus.SKIPPED,
                            completionDateTime = null
                        )
                        container.notificationHelper.cancelNotificationForDose(doseId)
                        container.alarmScheduler.cancelSnooze(doseId, medicationId)
                    }

                    NotificationHelper.ACTION_SNOOZE -> {
                        val settings = container.settingsRepository.settings.first()
                        container.notificationHelper.cancelNotificationForDose(doseId)
                        container.alarmScheduler.scheduleSnooze(
                            doseId = doseId,
                            medicationId = medicationId,
                            snoozeMinutes = settings.snoozeMinutes
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
