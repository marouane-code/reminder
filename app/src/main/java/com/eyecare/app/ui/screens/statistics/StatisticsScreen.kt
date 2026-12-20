package com.eyecare.app.ui.screens.statistics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.InsertChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eyecare.app.domain.util.ColorUtils
import com.eyecare.app.ui.components.AdherenceRing
import com.eyecare.app.ui.components.ChartLegendStrip
import com.eyecare.app.ui.components.DailyAdherenceBarChart
import com.eyecare.app.ui.components.DoseBreakdownDonutChart
import com.eyecare.app.ui.components.EmptyStateCard
import com.eyecare.app.ui.components.MedicationAvatar
import com.eyecare.app.ui.components.SectionHeader

import com.eyecare.app.ui.localization.strings

@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
    onOpenHistory: () -> Unit,
    onOpenMedication: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val appStrings = strings

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = appStrings.statsTitle,
                        style = MaterialTheme.typography.headlineLarge
                    )
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Rounded.History, contentDescription = appStrings.history)
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    StatsRange.entries.forEachIndexed { index, range ->
                        SegmentedButton(
                            selected = state.selectedRange == range,
                            onClick = { viewModel.selectRange(range) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = StatsRange.entries.size
                            )
                        ) {
                            Text(range.label)
                        }
                    }
                }
            }

            // Overall Adherence Ring Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        AdherenceRing(
                            percent = state.resolvedAdherencePercent,
                            size = 108.dp,
                            strokeWidth = 11.dp,
                            label = "Resolved"
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Adherence Overview",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Calculated over completed, missed, and skipped doses in the last ${state.selectedRange.label.lowercase()}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${state.summary.takenCount} taken of ${state.summary.totalScheduled} scheduled",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Daily Trend Bar Chart
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Daily Adherence Chart",
                            style = MaterialTheme.typography.titleMedium
                        )
                        DailyAdherenceBarChart(points = state.dailyPoints)
                        ChartLegendStrip()
                    }
                }
            }

            // Taken vs Missed vs Skipped Breakdown Donut
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Taken vs Missed Breakdown",
                            style = MaterialTheme.typography.titleMedium
                        )
                        DoseBreakdownDonutChart(
                            taken = state.summary.takenCount,
                            missed = state.summary.missedCount,
                            skipped = state.summary.skippedCount,
                            upcoming = state.summary.upcomingCount
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Per-Medication Progress",
                    actionLabel = "Full History",
                    onActionClick = onOpenHistory
                )
            }

            if (state.medicationStats.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.InsertChart,
                        title = "No medication data yet",
                        subtitle = "Add medications and log doses to see adherence charts and treatment progress."
                    )
                }
            } else {
                items(state.medicationStats, key = { it.medication.id }) { item ->
                    val accent = ColorUtils.parseHexColor(item.medication.colorHex)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMedication(item.medication.id) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MedicationAvatar(
                                    name = item.medication.name,
                                    imageUri = item.medication.imageUri,
                                    colorHex = item.medication.colorHex,
                                    size = 44.dp,
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.medication.name +
                                            if (item.medication.isArchived) " (Archived)" else "",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Taken ${item.summary.takenCount} • Missed ${item.summary.missedCount} • Skipped ${item.summary.skippedCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${item.summary.adherencePercent.toInt()}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (item.summary.adherencePercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = accent,
                                trackColor = accent.copy(alpha = 0.16f),
                                strokeCap = StrokeCap.Round
                            )
                            if (item.medication.endDate != null) {
                                Text(
                                    text = "Treatment progress: Day ${item.progress.elapsedDays} of ${item.progress.totalDays ?: 0}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
