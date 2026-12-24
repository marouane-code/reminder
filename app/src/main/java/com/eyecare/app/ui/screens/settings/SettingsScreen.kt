package com.eyecare.app.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eyecare.app.EyeCareApplication
import com.eyecare.app.domain.model.AppLanguage
import com.eyecare.app.domain.model.AppTheme
import com.eyecare.app.domain.model.ThemeMode
import com.eyecare.app.notifications.ReminderDiagnostics
import com.eyecare.app.ui.localization.strings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenHistory: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val app = context.applicationContext as EyeCareApplication
    val lifecycleOwner = LocalLifecycleOwner.current

    var diagnostics by remember {
        mutableStateOf(
            ReminderDiagnostics.collect(
                context = context,
                alarmScheduler = app.container.alarmScheduler,
                notificationHelper = app.container.notificationHelper
            )
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        diagnostics = ReminderDiagnostics.collect(
            context = context,
            alarmScheduler = app.container.alarmScheduler,
            notificationHelper = app.container.notificationHelper
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                diagnostics = ReminderDiagnostics.collect(
                    context = context,
                    alarmScheduler = app.container.alarmScheduler,
                    notificationHelper = app.container.notificationHelper
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var rescheduledToast by remember { mutableStateOf(false) }
    var testAlarmScheduled by remember { mutableStateOf(false) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineLarge
                )
            }

            // Appearance & Language Card
            item {
                SettingsCard(title = strings.appearanceAndFormat) {
                    Text(
                        text = strings.themeMode,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = ThemeMode.entries.size
                                )
                            ) {
                                Text(strings.labelFor(mode))
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = strings.colorTheme,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppTheme.entries.forEach { theme ->
                            val selected = settings.appTheme == theme
                            val swatchColor = Color(theme.previewHex)
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setAppTheme(theme) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .then(
                                                if (selected) {
                                                    Modifier.border(1.5.dp, Color.White, CircleShape)
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                },
                                label = { Text(strings.labelFor(theme)) }
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = strings.language,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.appLanguage == lang,
                                onClick = { viewModel.setAppLanguage(lang) },
                                label = {
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.SYSTEM -> strings.themeSystem
                                            AppLanguage.ENGLISH -> "English"
                                            AppLanguage.ARABIC -> "العربية"
                                            AppLanguage.FRENCH -> "Français"
                                            AppLanguage.DARIJA -> "الدارجة المغربية"
                                        }
                                    )
                                }
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsToggleRow(
                        title = strings.use24HourFormat,
                        subtitle = strings.use24HourSub,
                        checked = settings.use24HourTime,
                        onCheckedChange = viewModel::setUse24HourTime
                    )
                }
            }

            // Reminders & Alarms Card
            item {
                SettingsCard(title = strings.remindersAndAlarms) {
                    SettingsToggleRow(
                        title = strings.enableReminders,
                        subtitle = strings.enableRemindersSub,
                        checked = settings.remindersEnabled,
                        onCheckedChange = viewModel::setRemindersEnabled
                    )
                    SettingsToggleRow(
                        title = strings.vibration,
                        subtitle = strings.vibrationSub,
                        checked = settings.notificationVibration,
                        onCheckedChange = viewModel::setNotificationVibration
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = strings.snoozeDuration,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 30).forEach { mins ->
                            FilterChip(
                                selected = settings.snoozeMinutes == mins,
                                onClick = { viewModel.setSnoozeMinutes(mins) },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = strings.markOverdueAfter,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60, 120, 180).forEach { mins ->
                            FilterChip(
                                selected = settings.missedGraceMinutes == mins,
                                onClick = { viewModel.setMissedGraceMinutes(mins) },
                                label = {
                                    Text(if (mins >= 60) "${mins / 60}h" else "${mins}m")
                                }
                            )
                        }
                    }
                }
            }

            // Permissions & Diagnostics Card
            item {
                SettingsCard(title = strings.permissionsAndMaintenance) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Notifications,
                        title = strings.notificationPermission,
                        subtitle = if (diagnostics.postNotificationsGranted) {
                            "Granted • Channel importance ${diagnostics.channelImportance}"
                        } else {
                            "Not granted — tap to allow or open settings"
                        },
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !diagnostics.postNotificationsGranted) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Alarm,
                        title = strings.exactAlarmPermission,
                        subtitle = if (diagnostics.canScheduleExactAlarms) {
                            "Granted • ${diagnostics.scheduledAlarmsCount} alarms queued (5m early)"
                        } else {
                            "Denied — tap to enable exact timing"
                        },
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                runCatching { context.startActivity(intent) }
                            }
                        }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = "Battery Optimization",
                        subtitle = if (diagnostics.ignoringBatteryOptimizations) {
                            "Unrestricted — reliable background alarms"
                        } else {
                            "Optimized — tap to set Unrestricted for reliable alarms"
                        },
                        onClick = {
                            ReminderDiagnostics.openBatteryOptimizationSettings(context)
                        }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Refresh,
                        title = strings.syncAndReschedule,
                        subtitle = if (rescheduledToast) {
                            val nextInfo = diagnostics.nextTriggerFormatted ?: "no future doses"
                            "Refreshed • Next 5m-early alarm: $nextInfo"
                        } else {
                            diagnostics.nextTriggerFormatted?.let {
                                "Next 5m-early alarm: $it"
                            } ?: "Run maintenance and rebuild upcoming alarms"
                        },
                        onClick = {
                            viewModel.rescheduleRemindersNow()
                            rescheduledToast = true
                            diagnostics = ReminderDiagnostics.collect(
                                context = context,
                                alarmScheduler = app.container.alarmScheduler,
                                notificationHelper = app.container.notificationHelper
                            )
                        }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Test 10s Exact Alarm",
                        subtitle = if (testAlarmScheduled) {
                            "Test alarm scheduled — notification will fire in 10 seconds"
                        } else {
                            "Verify AlarmManager + Receiver + Notification pipeline"
                        },
                        onClick = {
                            app.container.alarmScheduler.scheduleTestAlarmInSeconds(10)
                            testAlarmScheduled = true
                        }
                    )
                }
            }

            // Data & History Card
            item {
                SettingsCard(title = strings.historyAndData) {
                    SettingsActionRow(
                        icon = Icons.Rounded.History,
                        title = strings.historyTitle,
                        subtitle = strings.archivedMedications,
                        onClick = onOpenHistory
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.DeleteForever,
                        title = strings.eraseDoseHistory,
                        subtitle = "Removes all logged history and archived medications",
                        isDestructive = true,
                        onClick = { showClearHistoryDialog = true }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.DeleteForever,
                        title = strings.eraseAllData,
                        subtitle = "Deletes all medications, schedules, photos, and history",
                        isDestructive = true,
                        onClick = { showClearAllDialog = true }
                    )
                }
            }

            item {
                Text(
                    text = "DIR DWA v1.0.0 • Offline-first medication reminder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text(strings.eraseDoseHistory) },
            text = {
                Text("This removes all historical dose logs and archived medications. Active medications will remain.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllHistory()
                        showClearHistoryDialog = false
                    }
                ) {
                    Text(strings.erase, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text(strings.eraseAllData) },
            text = {
                Text("This permanently deletes every medication, reminder schedule, saved photo, and dose record on this device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllData()
                        showClearAllDialog = false
                    }
                ) {
                    Text(strings.eraseAll, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isDestructive) color else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = color)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
