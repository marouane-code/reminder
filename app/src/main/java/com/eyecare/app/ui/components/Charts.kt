package com.eyecare.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyecare.app.domain.model.DailyAdherencePoint
import com.eyecare.app.ui.theme.StatusMissed
import com.eyecare.app.ui.theme.StatusSkipped
import com.eyecare.app.ui.theme.StatusTaken
import com.eyecare.app.ui.theme.StatusUpcoming
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun AdherenceRing(
    percent: Float,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    strokeWidth: Dp = 10.dp,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    label: String = "Adherence"
) {
    val clamped = percent.coerceIn(0f, 100f)
    val animatedSweep by animateFloatAsState(
        targetValue = (clamped / 100f) * 360f,
        animationSpec = tween(durationMillis = 700),
        label = "adherence_ring"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (animatedSweep > 0f) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${clamped.toInt()}%",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
        }
    }
}

@Composable
fun DailyAdherenceBarChart(
    points: List<DailyAdherencePoint>,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val showLabels = points.size <= 14

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val count = points.size
            val slotWidth = size.width / count.toFloat()
            val barWidth = (slotWidth * 0.56f).coerceIn(4f, 36f)
            val maxHeight = size.height - 8f
            val maxTotal = (points.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)

            points.forEachIndexed { index, point ->
                val x = index * slotWidth + (slotWidth - barWidth) / 2f

                // Track background
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, maxHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )

                if (point.total > 0) {
                    val unitHeight = maxHeight / maxTotal.toFloat()
                    var currentBottom = maxHeight

                    // Stack bottom-to-top: Taken, Missed, Skipped, Upcoming
                    val segments = listOf(
                        point.taken to StatusTaken,
                        point.missed to StatusMissed,
                        point.skipped to StatusSkipped,
                        point.upcoming to StatusUpcoming.copy(alpha = 0.55f)
                    )
                    segments.forEach { (value, color) ->
                        if (value > 0) {
                            val h = (value * unitHeight).coerceAtLeast(4f)
                            val top = (currentBottom - h).coerceAtLeast(0f)
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x, top),
                                size = Size(barWidth, currentBottom - top),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                            currentBottom = top
                        }
                    }
                }
            }
        }

        if (showLabels && points.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                points.forEach { point ->
                    val label = if (points.size <= 7) {
                        point.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                            .take(2)
                    } else {
                        point.date.dayOfMonth.toString()
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (points.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${points.first().date.monthValue}/${points.first().date.dayOfMonth}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${points.last().date.monthValue}/${points.last().date.dayOfMonth}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun DoseBreakdownDonutChart(
    taken: Int,
    missed: Int,
    skipped: Int,
    upcoming: Int,
    modifier: Modifier = Modifier
) {
    val total = (taken + missed + skipped + upcoming).coerceAtLeast(0)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(modifier = Modifier.size(128.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(128.dp)) {
                val stroke = 22f
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)

                if (total == 0) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                } else {
                    val segments = listOf(
                        taken to StatusTaken,
                        missed to StatusMissed,
                        skipped to StatusSkipped,
                        upcoming to StatusUpcoming
                    )
                    var start = -90f
                    segments.forEach { (count, color) ->
                        if (count > 0) {
                            val sweep = (count.toFloat() / total.toFloat()) * 360f
                            drawArc(
                                color = color,
                                startAngle = start,
                                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Butt)
                            )
                            start += sweep
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = total.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "doses",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            LegendCountRow("Taken", taken, StatusTaken)
            LegendCountRow("Missed", missed, StatusMissed)
            LegendCountRow("Skipped", skipped, StatusSkipped)
            LegendCountRow("Upcoming", upcoming, StatusUpcoming)
        }
    }
}

@Composable
private fun LegendCountRow(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ChartLegendStrip(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SmallLegendItem("Taken", StatusTaken)
        SmallLegendItem("Missed", StatusMissed)
        SmallLegendItem("Skipped", StatusSkipped)
        SmallLegendItem("Upcoming", StatusUpcoming.copy(alpha = 0.65f))
    }
}

@Composable
private fun SmallLegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
