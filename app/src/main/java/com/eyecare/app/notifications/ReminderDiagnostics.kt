package com.eyecare.app.notifications

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class ReminderDiagnosticReport(
    val postNotificationsGranted: Boolean,
    val notificationsEnabledInOs: Boolean,
    val channelImportance: Int,
    val canScheduleExactAlarms: Boolean,
    val ignoringBatteryOptimizations: Boolean,
    val scheduledAlarmsCount: Int,
    val nextTriggerFormatted: String?
)

object ReminderDiagnostics {
    private const val TAG = "ReminderDiagnostics"

    fun collect(
        context: Context,
        alarmScheduler: AlarmScheduler,
        notificationHelper: NotificationHelper
    ): ReminderDiagnosticReport {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val ignoringBattery = pm.isIgnoringBatteryOptimizations(context.packageName)
        val nextMillis = alarmScheduler.getNextScheduledTriggerMillis()
        val nextFormatted = nextMillis?.let {
            Instant.ofEpochMilli(it)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("MMM d, h:mm:ss a"))
        }

        val report = ReminderDiagnosticReport(
            postNotificationsGranted = notificationHelper.hasNotificationPermission(),
            notificationsEnabledInOs = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            channelImportance = notificationHelper.getChannelImportance(),
            canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms(),
            ignoringBatteryOptimizations = ignoringBattery,
            scheduledAlarmsCount = alarmScheduler.getScheduledAlarmCount(),
            nextTriggerFormatted = nextFormatted
        )
        logReport(report)
        return report
    }

    fun logReport(report: ReminderDiagnosticReport) {
        val channelOk = report.channelImportance >= NotificationManager.IMPORTANCE_DEFAULT
        Log.i(
            TAG,
            "Diagnostics: sdk=${Build.VERSION.SDK_INT}, " +
                "postNotif=${report.postNotificationsGranted}, " +
                "osEnabled=${report.notificationsEnabledInOs}, " +
                "channelImportance=${report.channelImportance} (ok=$channelOk), " +
                "exactAlarm=${report.canScheduleExactAlarms}, " +
                "ignoringBatteryOpt=${report.ignoringBatteryOptimizations}, " +
                "scheduledCount=${report.scheduledAlarmsCount}, " +
                "next5mTrigger=${report.nextTriggerFormatted}"
        )
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            runCatching { context.startActivity(fallback) }
        }
    }
}
