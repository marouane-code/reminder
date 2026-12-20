package com.eyecare.app.ui.screens.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.util.DateTimeUtils
import com.eyecare.app.ui.components.DoseAgendaCard
import com.eyecare.app.ui.components.EmptyStateCard
import com.eyecare.app.ui.components.SectionHeader
import com.eyecare.app.ui.theme.StatusMissed
import com.eyecare.app.ui.theme.StatusSkipped
import com.eyecare.app.ui.theme.StatusTaken
import com.eyecare.app.ui.theme.StatusUpcoming
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

import com.eyecare.app.ui.localization.strings

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onOpenMedication: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    val appStrings = strings

    val dates = remember(state.viewMode, state.displayedMonth, state.selectedDate) {
        if (state.viewMode == CalendarViewMode.WEEK) {
            val start = state.selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            (0..6).map { start.plusDays(it.toLong()) }
        } else {
            val start = state.displayedMonth
                .atDay(1)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val end = state.displayedMonth
                .atEndOfMonth()
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            val result = mutableListOf<LocalDate>()
            var cursor = start
            while (!cursor.isAfter(end)) {
                result.add(cursor)
                cursor = cursor.plusDays(1)
            }
            result
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = appStrings.calendarTitle,
                        style = MaterialTheme.typography.headlineLarge
                    )
                    TextButton(onClick = viewModel::goToToday) {
                        Text("Today")
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    CalendarViewMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = state.viewMode == mode,
                            onClick = { viewModel.setViewMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = CalendarViewMode.entries.size
                            )
                        ) {
                            Text(mode.label)
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = viewModel::previousPeriod) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous")
                            }
                            Text(
                                text = DateTimeUtils.formatMonthYear(state.displayedMonth.atDay(1)),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(onClick = viewModel::nextPeriod) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next")
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        dates.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                week.forEach { date ->
                                    val isCurrentMonth = date.month == state.displayedMonth.month
                                    val isSelected = date == state.selectedDate
                                    val isToday = date == today
                                    val dayDoses = state.dosesByDate[date].orEmpty()

                                    CalendarDayCell(
                                        date = date,
                                        isCurrentMonth = isCurrentMonth || state.viewMode == CalendarViewMode.WEEK,
                                        isSelected = isSelected,
                                        isToday = isToday,
                                        doses = dayDoses,
                                        onClick = { viewModel.selectDate(date) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = DateTimeUtils.formatDisplayDate(state.selectedDate))
            }

            if (state.selectedDayDoses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "No doses on this day",
                        subtitle = "Select another highlighted date to inspect its schedule or adherence history."
                    )
                }
            } else {
                items(state.selectedDayDoses, key = { it.id }) { dose ->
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
private fun CalendarDayCell(
    date: LocalDate,
    isCurrentMonth: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    doses: List<MedicationDose>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.surface
    }
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        !isCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = modifier
            .aspectRatio(0.95f)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
            color = textColor
        )
        Spacer(modifier = Modifier.height(3.dp))
        if (doses.isNotEmpty()) {
            val dotColor = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                doses.any { it.status == DoseStatus.MISSED } -> StatusMissed
                doses.all { it.status == DoseStatus.TAKEN } -> StatusTaken
                doses.any { it.status == DoseStatus.SKIPPED } &&
                    doses.none { it.status == DoseStatus.UPCOMING } -> StatusSkipped
                else -> StatusUpcoming
            }
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        } else {
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
