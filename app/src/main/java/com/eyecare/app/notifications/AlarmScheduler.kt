package com.eyecare.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.eyecare.app.domain.model.MedicationDose
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs

/**
 * Schedules exact alarms with AlarmManager and keeps a registry of active request codes
 * so edits, pauses, completions, deletes, and timezone changes never leave orphaned alarms.
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "eyecare_alarm_registry"
        private const val KEY_ACTIVE_REQUESTS = "active_request_codes"
        private const val KEY_NOTIFIED_PREFIX = "notified_"
        private const val SNOOZE_OFFSET = 500_000_000
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun rescheduleAll(upcomingDoses: List<MedicationDose>, remindersEnabled: Boolean) {
        cancelAllScheduledAlarms()
        if (!remindersEnabled) return

        val now = LocalDateTime.now()
        val zone = ZoneId.systemDefault()
        val registered = mutableSetOf<String>()

        upcomingDoses
            .filter { it.scheduledDateTime.isAfter(now.minusSeconds(15)) && !it.medicationIsArchived }
            .sortedBy { it.scheduledDateTime }
            .take(120) // Keep well below Android PendingIntent limits; rolling maintenance refreshes daily
            .forEach { dose ->
                val triggerMillis = dose.scheduledDateTime
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
                val requestCode = requestCodeForDose(dose.id, isSnooze = false)
                val pendingIntent = buildAlarmPendingIntent(
                    doseId = dose.id,
                    medicationId = dose.medicationId,
                    isSnooze = false,
                    requestCode = requestCode
                )
                setAlarmAt(triggerMillis, pendingIntent)
                registered.add("$requestCode:${dose.id}:${dose.medicationId}")
            }

        prefs.edit().putStringSet(KEY_ACTIVE_REQUESTS, registered).apply()
    }

    fun scheduleSnooze(doseId: String, medicationId: String, snoozeMinutes: Int) {
        val triggerMillis = System.currentTimeMillis() + (snoozeMinutes.coerceAtLeast(1) * 60_000L)
        val requestCode = requestCodeForDose(doseId, isSnooze = true)
        val pendingIntent = buildAlarmPendingIntent(
            doseId = doseId,
            medicationId = medicationId,
            isSnooze = true,
            requestCode = requestCode
        )
        setAlarmAt(triggerMillis, pendingIntent)
    }

    fun cancelSnooze(doseId: String, medicationId: String) {
        val requestCode = requestCodeForDose(doseId, isSnooze = true)
        val pendingIntent = buildAlarmPendingIntent(
            doseId = doseId,
            medicationId = medicationId,
            isSnooze = true,
            requestCode = requestCode
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun cancelAllScheduledAlarms() {
        val existing = prefs.getStringSet(KEY_ACTIVE_REQUESTS, emptySet()).orEmpty()
        existing.forEach { entry ->
            val parts = entry.split(":", limit = 3)
            if (parts.size == 3) {
                val requestCode = parts[0].toIntOrNull() ?: return@forEach
                val doseId = parts[1]
                val medicationId = parts[2]
                val pi = buildAlarmPendingIntent(doseId, medicationId, false, requestCode)
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
        prefs.edit().putStringSet(KEY_ACTIVE_REQUESTS, emptySet()).apply()
    }

    /**
     * Prevents duplicate notifications for the same dose firing within a short window.
     */
    fun shouldNotifyAndRecord(doseId: String, isSnooze: Boolean): Boolean {
        if (isSnooze) return true
        val key = KEY_NOTIFIED_PREFIX + doseId
        val lastMillis = prefs.getLong(key, 0L)
        val now = System.currentTimeMillis()
        if (now - lastMillis < 90_000L) return false
        prefs.edit().putLong(key, now).apply()
        return true
    }

    private fun setAlarmAt(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 1_000L)
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    safeTrigger,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    safeTrigger,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                safeTrigger,
                pendingIntent
            )
        }
    }

    private fun buildAlarmPendingIntent(
        doseId: String,
        medicationId: String,
        isSnooze: Boolean,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MedicationAlarmReceiver::class.java).apply {
            action = "com.eyecare.app.ALARM_${if (isSnooze) "SNOOZE" else "DOSE"}"
            putExtra(NotificationHelper.EXTRA_DOSE_ID, doseId)
            putExtra(NotificationHelper.EXTRA_MEDICATION_ID, medicationId)
            putExtra(NotificationHelper.EXTRA_IS_SNOOZE, isSnooze)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCodeForDose(doseId: String, isSnooze: Boolean): Int {
        val base = abs(doseId.hashCode()) % 400_000_000
        return if (isSnooze) base + SNOOZE_OFFSET else base
    }
}
