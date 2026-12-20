package com.eyecare.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.eyecare.app.MainActivity
import com.eyecare.app.R
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.util.ColorUtils
import com.eyecare.app.domain.util.DateTimeUtils
import kotlin.math.abs

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "eyecare_reminders"
        const val EXTRA_DOSE_ID = "extra_dose_id"
        const val EXTRA_MEDICATION_ID = "extra_medication_id"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val ACTION_MARK_TAKEN = "com.eyecare.app.ACTION_MARK_TAKEN"
        const val ACTION_SNOOZE = "com.eyecare.app.ACTION_SNOOZE"
        const val ACTION_SKIP = "com.eyecare.app.ACTION_SKIP"

        fun notificationIdForDose(doseId: String): Int = abs(doseId.hashCode()).coerceAtLeast(1)
    }

    fun createNotificationChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_description)
            enableVibration(true)
            setShowBadge(true)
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

    fun showDoseReminderNotification(
        dose: MedicationDose,
        snoozeMinutes: Int,
        use24HourTime: Boolean,
        vibrationEnabled: Boolean,
        isSnooze: Boolean = false
    ) {
        if (!hasNotificationPermission()) return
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
            dose.medicationName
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
