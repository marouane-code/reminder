package com.eyecare.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.model.TreatmentStatus
import java.time.ZoneId

/**
 * Schedules exact alarms with AlarmManager 5 minutes before each dose's scheduled time
 * and keeps a registry of active request codes so edits, pauses, completions, deletes,
 * and timezone changes never leave orphaned alarms.
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val TAG = "AlarmScheduler"
        private const val PREFS_NAME = "eyecare_alarm_registry"
        private const val KEY_ACTIVE_REQUESTS = "active_request_codes"
        private const val KEY_NEXT_TRIGGER_MILLIS = "next_trigger_millis"
        private const val KEY_NOTIFIED_PREFIX = "notified_"
        private const val SNOOZE_OFFSET = 500_000_000
        private const val TEST_REQUEST_CODE = 999_001

        const val REMINDER_LEAD_TIME_MINUTES = 5L
        const val REMINDER_LEAD_TIME_MILLIS = REMINDER_LEAD_TIME_MINUTES * 60_000L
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
        if (!remindersEnabled) {
            prefs.edit().remove(KEY_NEXT_TRIGGER_MILLIS).apply()
            Log.d(TAG, "Reminders disabled; cleared all scheduled alarms.")
            return
        }

        val nowMillis = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val registered = mutableSetOf<String>()
        var earliestTriggerMillis: Long? = null

        upcomingDoses
            .asSequence()
            .filter {
                it.status == DoseStatus.UPCOMING &&
                    !it.medicationIsArchived &&
                    it.medicationStatus == TreatmentStatus.ACTIVE
            }
            .sortedBy { it.scheduledDateTime }
            .forEach { dose ->
                if (registered.size >= 120) return@forEach

                val scheduledMillis = dose.scheduledDateTime
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
                val triggerMillis = scheduledMillis - REMINDER_LEAD_TIME_MILLIS

                // Never schedule stale past alarms.
                if (triggerMillis <= nowMillis) {
                    Log.d(
                        TAG,
                        "Skipping stale 5m-prior alarm for dose=${dose.id} (${dose.medicationName}), triggerMillis=$triggerMillis <= now=$nowMillis"
                    )
                    return@forEach
                }

                val requestCode = requestCodeForDose(
                    doseId = dose.id,
                    scheduledMillis = scheduledMillis,
                    isSnooze = false
                )
                val pendingIntent = buildAlarmPendingIntent(
                    doseId = dose.id,
                    medicationId = dose.medicationId,
                    isSnooze = false,
                    requestCode = requestCode
                )
                setAlarmAt(triggerMillis, pendingIntent)
                registered.add("$requestCode:${dose.id}:${dose.medicationId}:$scheduledMillis")
                if (earliestTriggerMillis == null || triggerMillis < earliestTriggerMillis!!) {
                    earliestTriggerMillis = triggerMillis
                }
            }

        prefs.edit()
            .putStringSet(KEY_ACTIVE_REQUESTS, registered)
            .apply {
                if (earliestTriggerMillis != null) {
                    putLong(KEY_NEXT_TRIGGER_MILLIS, earliestTriggerMillis!!)
                } else {
                    remove(KEY_NEXT_TRIGGER_MILLIS)
                }
            }
            .apply()

        Log.d(
            TAG,
            "Scheduled ${registered.size} alarms (5m prior). exact=${canScheduleExactAlarms()}, nextTrigger=$earliestTriggerMillis"
        )
    }

    fun scheduleSnooze(doseId: String, medicationId: String, snoozeMinutes: Int) {
        val nowMillis = System.currentTimeMillis()
        val triggerMillis = nowMillis + (snoozeMinutes.coerceAtLeast(1) * 60_000L)
        val requestCode = requestCodeForDose(
            doseId = doseId,
            scheduledMillis = triggerMillis,
            isSnooze = true
        )
        val pendingIntent = buildAlarmPendingIntent(
            doseId = doseId,
            medicationId = medicationId,
            isSnooze = true,
            requestCode = requestCode
        )
        setAlarmAt(triggerMillis, pendingIntent)
        Log.d(TAG, "Scheduled snooze for dose=$doseId in ${snoozeMinutes}m at $triggerMillis")
    }

    fun cancelSnooze(doseId: String, medicationId: String) {
        val requestCode = requestCodeForDose(
            doseId = doseId,
            scheduledMillis = 0L,
            isSnooze = true
        )
        val pendingIntent = buildAlarmPendingIntent(
            doseId = doseId,
            medicationId = medicationId,
            isSnooze = true,
            requestCode = requestCode
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun scheduleTestAlarmInSeconds(seconds: Int = 10): Long {
        val triggerMillis = System.currentTimeMillis() + (seconds.coerceAtLeast(3) * 1_000L)
        val intent = Intent(context, MedicationAlarmReceiver::class.java).apply {
            action = "com.eyecare.app.ALARM_TEST"
            putExtra(NotificationHelper.EXTRA_IS_TEST, true)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            TEST_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarmAt(triggerMillis, pendingIntent)
        Log.d(TAG, "Scheduled test alarm in ${seconds}s at $triggerMillis (exact=${canScheduleExactAlarms()})")
        return triggerMillis
    }

    fun getScheduledAlarmCount(): Int {
        return prefs.getStringSet(KEY_ACTIVE_REQUESTS, emptySet()).orEmpty().size
    }

    fun getNextScheduledTriggerMillis(): Long? {
        val value = prefs.getLong(KEY_NEXT_TRIGGER_MILLIS, -1L)
        return if (value > 0L) value else null
    }

    fun cancelAllScheduledAlarms() {
        val existing = prefs.getStringSet(KEY_ACTIVE_REQUESTS, emptySet()).orEmpty()
        existing.forEach { entry ->
            val parts = entry.split(":", limit = 4)
            if (parts.size >= 3) {
                val requestCode = parts[0].toIntOrNull() ?: return@forEach
                val doseId = parts[1]
                val medicationId = parts[2]
                val pi = buildAlarmPendingIntent(doseId, medicationId, false, requestCode)
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
        prefs.edit()
            .putStringSet(KEY_ACTIVE_REQUESTS, emptySet())
            .remove(KEY_NEXT_TRIGGER_MILLIS)
            .apply()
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
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm SecurityException; falling back to setAndAllowWhileIdle", se)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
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

    private fun requestCodeForDose(doseId: String, scheduledMillis: Long, isSnooze: Boolean): Int {
        val key = if (isSnooze) "$doseId:snooze" else "$doseId:$scheduledMillis"
        val positiveHash = (key.hashCode() and 0x7FFFFFFF) % 400_000_000
        return if (isSnooze) positiveHash + SNOOZE_OFFSET else positiveHash
    }
}
