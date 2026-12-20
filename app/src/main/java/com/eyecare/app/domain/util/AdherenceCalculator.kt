package com.eyecare.app.domain.util

import com.eyecare.app.domain.model.AdherenceSummary
import com.eyecare.app.domain.model.DailyAdherencePoint
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.MedicationDose
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

object AdherenceCalculator {

    /**
     * Computes summary statistics from a list of doses.
     * Adherence percentage is taken / (taken + missed + skipped) * 100.
     * If no doses have reached a final state yet, adherence is 0f unless totalScheduled > 0 and caller inspects counts.
     * For daily progress ring with upcoming doses remaining, we also expose [dailyCompletionPercent].
     */
    fun summarize(doses: List<MedicationDose>): AdherenceSummary {
        var taken = 0
        var missed = 0
        var skipped = 0
        var upcoming = 0
        for (dose in doses) {
            when (dose.status) {
                DoseStatus.TAKEN -> taken++
                DoseStatus.MISSED -> missed++
                DoseStatus.SKIPPED -> skipped++
                DoseStatus.UPCOMING -> upcoming++
            }
        }
        val total = doses.size
        val percent = if (total == 0) 0f else (taken.toFloat() / total.toFloat()) * 100f
        return AdherenceSummary(
            totalScheduled = total,
            takenCount = taken,
            missedCount = missed,
            skippedCount = skipped,
            upcomingCount = upcoming,
            adherencePercent = percent.coerceIn(0f, 100f)
        )
    }

    /**
     * Evaluates adherence strictly over resolved doses (TAKEN / (TAKEN + MISSED + SKIPPED)).
     */
    fun resolvedAdherencePercent(doses: List<MedicationDose>): Float {
        val summary = summarize(doses)
        val evaluated = summary.takenCount + summary.missedCount + summary.skippedCount
        if (evaluated == 0) return 0f
        return ((summary.takenCount.toFloat() / evaluated.toFloat()) * 100f).coerceIn(0f, 100f)
    }

    fun groupByDate(
        doses: List<MedicationDose>,
        startDate: LocalDate,
        endDate: LocalDate
    ): List<DailyAdherencePoint> {
        val grouped = doses.groupBy { it.scheduledDateTime.toLocalDate() }
        val result = mutableListOf<DailyAdherencePoint>()
        var cursor = startDate
        while (!cursor.isAfter(endDate)) {
            val dayDoses = grouped[cursor].orEmpty()
            result.add(
                DailyAdherencePoint(
                    date = cursor,
                    taken = dayDoses.count { it.status == DoseStatus.TAKEN },
                    missed = dayDoses.count { it.status == DoseStatus.MISSED },
                    skipped = dayDoses.count { it.status == DoseStatus.SKIPPED },
                    upcoming = dayDoses.count { it.status == DoseStatus.UPCOMING }
                )
            )
            cursor = cursor.plusDays(1)
        }
        return result
    }

    fun findNextUpcomingDose(
        doses: List<MedicationDose>,
        now: LocalDateTime = LocalDateTime.now()
    ): MedicationDose? {
        return doses
            .filter { it.status == DoseStatus.UPCOMING && !it.scheduledDateTime.isBefore(now) }
            .minByOrNull { it.scheduledDateTime }
    }

    fun formatCountdown(from: LocalDateTime, to: LocalDateTime): String {
        if (!to.isAfter(from)) return "00:00:00"
        val duration = Duration.between(from, to)
        val totalSeconds = duration.seconds.coerceAtLeast(0)
        val days = totalSeconds / 86400
        val hours = (totalSeconds % 86400) / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (days > 0) {
            String.format("%dd %02d:%02d:%02d", days, hours, minutes, seconds)
        } else {
            String.format("%02d:%02d:%02d", hours, minutes, seconds)
        }
    }
}
