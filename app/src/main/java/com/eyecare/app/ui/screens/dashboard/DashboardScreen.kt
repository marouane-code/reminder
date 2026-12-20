package com.eyecare.app.ui.screens.dashboard

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eyecare.app.EyeCareApplication
import com.eyecare.app.domain.model.Medication
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.model.TreatmentStatus
import com.eyecare.app.domain.util.ColorUtils
import com.eyecare.app.domain.util.DateTimeUtils
import com.eyecare.app.domain.util.TreatmentCalculator
import com.eyecare.app.ui.components.AdherenceRing
import com.eyecare.app.ui.components.DoseAgendaCard
import com.eyecare.app.ui.components.EmptyStateCard
import com.eyecare.app.ui.components.MedicationAvatar
import com.eyecare.app.ui.components.PermissionBanner
import com.eyecare.app.ui.components.SectionHeader
import com.eyecare.app.ui.components.TreatmentStatusBadge
import com.eyecare.app.ui.theme.StatusTaken
import com.eyecare.app.ui.theme.StatusUpcoming

import com.eyecare.app.ui.localization.strings

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onAddMedication: () -> Unit,
    onOpenMedication: (String) -> Unit,
    onOpenAgenda: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val app = context.applicationContext as EyeCareApplication
    val appStrings = strings

    var hasNotifPermission by remember {
        mutableStateOf(app.container.notificationHelper.hasNotificationPermission())
    }
    var canExactAlarm by remember {
        mutableStateOf(app.container.alarmScheduler.canScheduleExactAlarms())
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddMedication,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = appStrings.addMedicationTitle)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = appStrings.appName,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = DateTimeUtils.formatDisplayDate(state.today),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onOpenHistory) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = appStrings.history,
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Surface(
                            onClick = onAddMedication,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = appStrings.quickAddMedication,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    PermissionBanner(
                        title = appStrings.enableNotificationsTitle,
                        message = appStrings.enableNotificationsSub,
                        actionLabel = appStrings.allow,
                        onAction = {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    )
                }
            } else if (!canExactAlarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    PermissionBanner(
                        title = appStrings.exactAlarmPermission,
                        message = appStrings.enableRemindersSub,
                        actionLabel = appStrings.allow,
                        onAction = {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                            runCatching { context.startActivity(intent) }
                            canExactAlarm = app.container.alarmScheduler.canScheduleExactAlarms()
                        }
                    )
                }
            }

            // Live Clock + Daily Adherence Hero Card
            item {
                HeroClockAndAdherenceCard(
                    state = state,
                    onNextDoseClick = {
                        state.nextDose?.let { onOpenMedication(it.medicationId) }
                    }
                )
            }

            // Summary KPI Metrics Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricMiniCard(
                        icon = Icons.Rounded.Medication,
                        label = appStrings.active,
                        value = state.activeMedicationCount.toString(),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniCard(
                        icon = Icons.Rounded.Schedule,
                        label = appStrings.scheduled,
                        value = state.summary.totalScheduled.toString(),
                        accent = StatusUpcoming,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniCard(
                        icon = Icons.Rounded.CheckCircle,
                        label = appStrings.completed,
                        value = state.summary.takenCount.toString(),
                        accent = StatusTaken,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniCard(
                        icon = Icons.Rounded.PendingActions,
                        label = appStrings.remaining,
                        value = state.summary.remainingCount.toString(),
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Next Reminder Countdown Card
            if (state.nextDose != null && state.nextCountdown != null) {
                item {
                    NextReminderCard(
                        dose = state.nextDose!!,
                        countdown = state.nextCountdown!!,
                        use24HourTime = state.settings.use24HourTime,
                        onClick = { onOpenMedication(state.nextDose!!.medicationId) }
                    )
                }
            }

            // Medications Carousel
            item {
                SectionHeader(
                    title = "${appStrings.yourMedications} (${state.medications.size})",
                    actionLabel = appStrings.addNew,
                    onActionClick = onAddMedication
                )
            }

            if (state.medications.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Medication,
                        title = appStrings.noMedicationsYet,
                        subtitle = appStrings.createFirstMedication,
                        actionLabel = appStrings.addNew,
                        onAction = onAddMedication
                    )
                }
            } else {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(state.medications, key = { it.id }) { medication ->
                            DashboardMedicationCard(
                                medication = medication,
                                today = state.today,
                                use24HourTime = state.settings.use24HourTime,
                                onClick = { onOpenMedication(medication.id) }
                            )
                        }
                    }
                }
            }

            // Today's Agenda Preview
            if (state.todayDoses.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = appStrings.todaySummary,
                        actionLabel = appStrings.viewAll,
                        onActionClick = onOpenAgenda
                    )
                }

                items(state.todayDoses.take(5), key = { it.id }) { dose ->
                    DoseAgendaCard(
                        dose = dose,
                        use24HourTime = state.settings.use24HourTime,
                        onToggleTaken = { viewModel.markDoseTaken(dose.id) },
                        onSkip = { viewModel.skipDose(dose.id) },
                        onUndo = { viewModel.undoDose(dose.id) },
                        onCardClick = { onOpenMedication(dose.medicationId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroClockAndAdherenceCard(
    state: DashboardUiState,
    onNextDoseClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val appStrings = strings
    val containerBrush = Brush.linearGradient(
        colors = listOf(
            primary,
            primary.copy(alpha = 0.82f)
        )
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = state.nextDose != null, onClick = onNextDoseClick),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(containerBrush)
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appStrings.liveTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = DateTimeUtils.formatClock(state.now, state.settings.use24HourTime),
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(10.dp))
                val subtitle = if (state.summary.totalScheduled == 0) {
                    "No doses scheduled today"
                } else {
                    "${state.summary.takenCount} of ${state.summary.totalScheduled} doses taken today"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(10.dp)
            ) {
                AdherenceRing(
                    percent = state.summary.adherencePercent,
                    size = 92.dp,
                    strokeWidth = 9.dp,
                    activeColor = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    label = "Today"
                )
            }
        }
    }
}

@Composable
private fun MetricMiniCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NextReminderCard(
    dose: MedicationDose,
    countdown: String,
    use24HourTime: Boolean,
    onClick: () -> Unit
) {
    val accent = ColorUtils.parseHexColor(dose.medicationColorHex)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "NEXT REMINDER",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
                Text(
                    text = dose.medicationName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = DateTimeUtils.formatDateTime(dose.scheduledDateTime, use24HourTime),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.12f)
            ) {
                Text(
                    text = countdown,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun DashboardMedicationCard(
    medication: Medication,
    today: java.time.LocalDate,
    use24HourTime: Boolean,
    onClick: () -> Unit
) {
    val accent = ColorUtils.parseHexColor(medication.colorHex)
    val progress = TreatmentCalculator.calculateProgress(medication.startDate, medication.endDate, today)

    Card(
        modifier = Modifier
            .width(230.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MedicationAvatar(
                    name = medication.name,
                    imageUri = medication.imageUri,
                    colorHex = medication.colorHex,
                    size = 46.dp,
                    cornerRadius = 13.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = medication.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${medication.dosesPerDay}x daily",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val timesPreview = medication.schedules
                .filter { it.enabled }
                .take(3)
                .joinToString(" • ") { DateTimeUtils.formatTime(it.reminderTime, use24HourTime) }
            Text(
                text = timesPreview.ifBlank { "No active times" },
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (medication.endDate != null) {
                LinearProgressIndicator(
                    progress = { progress.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        medication.endDate == null -> "Open-ended"
                        medication.status == TreatmentStatus.COMPLETED -> "Finished"
                        progress.isBeforeStart -> "Starts ${DateTimeUtils.formatMonthDay(medication.startDate)}"
                        else -> "${progress.remainingDays ?: 0}d left"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TreatmentStatusBadge(status = medication.status)
            }
        }
    }
}
