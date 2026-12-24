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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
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
import com.eyecare.app.ui.theme.StatusMissed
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
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var hasNotifPermission by remember {
        mutableStateOf(app.container.notificationHelper.hasNotificationPermission())
    }
    var canExactAlarm by remember {
        mutableStateOf(app.container.alarmScheduler.canScheduleExactAlarms())
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val newNotif = app.container.notificationHelper.hasNotificationPermission()
                val newExact = app.container.alarmScheduler.canScheduleExactAlarms()
                val exactJustGranted = !canExactAlarm && newExact
                hasNotifPermission = newNotif
                canExactAlarm = newExact
                if (exactJustGranted) {
                    coroutineScope.launch {
                        app.container.rescheduleAllAlarms()
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Medication,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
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
                    }
                    Surface(
                        onClick = onOpenHistory,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = appStrings.history,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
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

            // Unified Hero Card: Next Dose / Live Time + Daily Progress
            item {
                HeroClockAndAdherenceCard(
                    state = state,
                    onNextDoseClick = {
                        state.nextDose?.let { onOpenMedication(it.medicationId) }
                    }
                )
            }

            // NEXT UP Countdown Card directly above Upcoming Doses
            item {
                NextUpCard(
                    nextDose = state.nextDose,
                    countdown = state.nextCountdown,
                    use24HourTime = state.settings.use24HourTime,
                    hasMedications = state.medications.isNotEmpty(),
                    onMarkTaken = { doseId -> viewModel.markDoseTaken(doseId) },
                    onCardClick = {
                        state.nextDose?.let { onOpenMedication(it.medicationId) }
                    }
                )
            }

            // Missed Doses Section (highlighted when any missed doses exist)
            if (state.missedDoses.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = StatusMissed,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "${appStrings.missedDoses} (${state.missedDoses.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusMissed
                            )
                        }
                    }
                }

                items(state.missedDoses.take(5), key = { "missed_${it.id}" }) { dose ->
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

            // Upcoming Doses Section
            if (state.medications.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = if (state.upcomingDoses.isNotEmpty()) {
                            "${appStrings.upcomingDoses} (${state.upcomingDoses.size})"
                        } else {
                            appStrings.upcomingDoses
                        },
                        actionLabel = appStrings.viewAll,
                        onActionClick = onOpenAgenda
                    )
                }

                if (state.upcomingDoses.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = StatusTaken,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = appStrings.noUpcomingDoses,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(state.upcomingDoses, key = { "upcoming_${it.id}" }) { dose ->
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
            primary.copy(alpha = 0.88f),
            MaterialTheme.colorScheme.secondary
        )
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = state.nextDose != null, onClick = onNextDoseClick),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(containerBrush)
        ) {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 36.dp, y = (-36).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            )
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .align(Alignment.BottomStart)
                    .offset(x = (-24).dp, y = 28.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f))
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = appStrings.liveTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = DateTimeUtils.formatClock(state.now, state.settings.use24HourTime),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val nextDoseText = if (state.nextDose != null && state.nextCountdown != null) {
                        "${state.nextDose.medicationName} • ${state.nextCountdown}"
                    } else if (state.summary.totalScheduled == 0) {
                        appStrings.noDosesToday
                    } else {
                        "${state.summary.takenCount} / ${state.summary.totalScheduled} ${appStrings.completed.lowercase()}"
                    }
                    Text(
                        text = nextDoseText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.nextDose != null && state.summary.totalScheduled > 0) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${state.summary.takenCount} / ${state.summary.totalScheduled} ${appStrings.completed.lowercase()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(10.dp)
                ) {
                    AdherenceRing(
                        percent = state.summary.adherencePercent,
                        size = 92.dp,
                        strokeWidth = 9.dp,
                        activeColor = Color.White,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        textColor = Color.White,
                        labelColor = Color.White.copy(alpha = 0.85f),
                        label = appStrings.adherenceRate.substringBefore(" ")
                    )
                }
            }
        }
    }
}

@Composable
private fun NextUpCard(
    nextDose: MedicationDose?,
    countdown: String?,
    use24HourTime: Boolean,
    hasMedications: Boolean,
    onMarkTaken: (String) -> Unit,
    onCardClick: () -> Unit
) {
    val appStrings = strings
    val primary = MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = nextDose != null, onClick = onCardClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Row: Bell/Alarm icon + NEXT UP on left; HH:MM:SS countdown pill on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "NEXT UP",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = primary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = primary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = countdown ?: "00:00:00",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            if (nextDose != null) {
                // Body: Medication thumbnail, name, clock icon + scheduled time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MedicationAvatar(
                        name = nextDose.medicationName,
                        imageUri = nextDose.medicationImageUri,
                        colorHex = nextDose.medicationColorHex,
                        size = 56.dp,
                        cornerRadius = 14.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = nextDose.medicationName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = DateTimeUtils.formatTime(
                                    nextDose.scheduledDateTime.toLocalTime(),
                                    use24HourTime
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Full-width primary action button
                Button(
                    onClick = { onMarkTaken(nextDose.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = appStrings.statusTaken,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = StatusTaken,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = if (hasMedications) appStrings.noUpcomingDoses else appStrings.noMedicationsYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
            .width(236.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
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
