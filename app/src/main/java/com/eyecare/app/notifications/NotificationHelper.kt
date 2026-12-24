package com.eyecare.app.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.eyecare.app.MainActivity
import com.eyecare.app.R
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.util.ColorUtils
import com.eyecare.app.domain.util.DateTimeUtils

class NotificationHelper(private val context: Context) {

    companion object {
        private const val TAG = "NotificationHelper"
        const val CHANNEL_ID = "eyecare_reminders"
        const val EXTRA_DOSE_ID = "extra_dose_id"
        const val EXTRA_MEDICATION_ID = "extra_medication_id"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_IS_TEST = "extra_is_test"
        const val ACTION_MARK_TAKEN = "com.eyecare.app.ACTION_MARK_TAKEN"
        const val ACTION_SNOOZE = "com.eyecare.app.ACTION_SNOOZE"
        const val ACTION_SKIP = "com.eyecare.app.ACTION_SKIP"
        private const val TEST_NOTIFICATION_ID = 999_001

        fun notificationIdForDose(doseId: String): Int =
            ((doseId.hashCode() and 0x7FFFFFFF) % 400_000_000) + 1
    }

    fun createNotificationChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .build()

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_description)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 250L, 150L, 250L)
            enableLights(true)
            setSound(soundUri, audioAttributes)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun getChannelImportance(): Int {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return manager.getNotificationChannel(CHANNEL_ID)?.importance
            ?: NotificationManager.IMPORTANCE_NONE
    }

    fun showDoseReminderNotification(
        dose: MedicationDose,
        snoozeMinutes: Int,
        use24HourTime: Boolean,
        vibrationEnabled: Boolean,
        isSnooze: Boolean = false
    ) {
        if (!hasNotificationPermission()) {
            Log.w(TAG, "Cannot show notification: POST_NOTIFICATIONS permission missing.")
            return
        }
        createNotificationChannel()

        val notificationId = notificationIdForDose(dose.id)
        val accentColor = ColorUtils.parseHexToInt(dose.medicationColorHex)
        val timeLabel = DateTimeUtils.formatTime(dose.scheduledDateTime.toLocalTime(), use24HourTime)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_MEDICATION_ID, dose.medicationId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val takenIntent = Intent(context, DoseActionReceiver::class.java).apply {
            action = ACTION_MARK_TAKEN
            putExtra(EXTRA_DOSE_ID, dose.id)
            putExtra(EXTRA_MEDICATION_ID, dose.medicationId)
        }
        val takenPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 100_000,
            takenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, DoseActionReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_DOSE_ID, dose.id)
            putExtra(EXTRA_MEDICATION_ID, dose.medicationId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 200_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val skipIntent = Intent(context, DoseActionReceiver::class.java).apply {
            action = ACTION_SKIP
            putExtra(EXTRA_DOSE_ID, dose.id)
            putExtra(EXTRA_MEDICATION_ID, dose.medicationId)
        }
        val skipPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 300_000,
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isSnooze) {
            "Snoozed Reminder: ${dose.medicationName}"
        } else {
            "${dose.medicationName} • In ${AlarmScheduler.REMINDER_LEAD_TIME_MINUTES} min"
        }

        val body = buildString {
            append("Scheduled for $timeLabel")
            if (dose.medicationDescription.isNotBlank()) {
                append(" • ${dose.medicationDescription}")
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_eye)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(accentColor)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_LIGHTS)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(contentPendingIntent)
            .addAction(0, context.getString(R.string.action_mark_taken), takenPendingIntent)
            .addAction(
                0,
                "${context.getString(R.string.action_snooze)} (${snoozeMinutes}m)",
                snoozePendingIntent
            )
            .addAction(0, context.getString(R.string.action_skip), skipPendingIntent)

        if (!vibrationEnabled) {
            builder.setVibrate(longArrayOf(0L))
        }

        loadThumbnail(dose.medicationImageUri)?.let { bitmap ->
            builder.setLargeIcon(bitmap)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            Log.d(TAG, "Posted notification id=$notificationId for dose=${dose.id} (${dose.medicationName})")
        }.onFailure { err ->
            Log.e(TAG, "Failed to post notification id=$notificationId", err)
        }
    }

    fun showTestReminderNotification(isFromAlarm: Boolean = false) {
        if (!hasNotificationPermission()) {
            Log.w(TAG, "Cannot show test notification: POST_NOTIFICATIONS permission missing.")
            return
        }
        createNotificationChannel()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            TEST_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isFromAlarm) {
            "DIR DWA • Exact Alarm Verified"
        } else {
            "DIR DWA • Test Reminder"
        }
        val body = if (isFromAlarm) {
            "Background AlarmManager broadcast & 5-minute-prior notification channel are working."
        } else {
            "Notification channel, sound, and vibration are working properly."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_eye)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_LIGHTS)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, notification)
        }
    }

    fun cancelNotificationForDose(doseId: String) {
        NotificationManagerCompat.from(context).cancel(notificationIdForDose(doseId))
    }

    private fun loadThumbnail(uriString: String?): Bitmap? {
        if (uriString.isNullOrBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val raw = BitmapFactory.decodeStream(stream) ?: return null
                Bitmap.createScaledBitmap(raw, 192, 192, true)
            }
        }.getOrNull()
    }
}
