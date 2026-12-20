package com.eyecare.app.domain.util

import com.eyecare.app.domain.model.DurationUnit
import com.eyecare.app.domain.model.Medication
import com.eyecare.app.domain.model.TreatmentProgress
import com.eyecare.app.domain.model.TreatmentStatus
import com.eyecare.app.domain.model.TreatmentType
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object TreatmentCalculator {

    /**
     * Calculates inclusive treatment end date based on start date, type, and duration value.
     * Example: start 2026-12-01, 7 days -> end 2026-12-07 (7 calendar days inclusive).
     * Returns null for OPEN_ENDED treatments or invalid non-positive duration values.
     */
    fun calculateEndDate(
        startDate: LocalDate,
        treatmentType: TreatmentType,
        durationValue: Int?
    ): LocalDate? {
        if (treatmentType == TreatmentType.OPEN_ENDED) return null
        val value = durationValue ?: return null
        if (value <= 0) return null
        return when (treatmentType) {
            TreatmentType.FIXED_DAYS -> startDate.plusDays((value - 1).toLong())
            TreatmentType.FIXED_WEEKS -> startDate.plusWeeks(value.toLong()).minusDays(1)
            TreatmentType.FIXED_MONTHS -> startDate.plusMonths(value.toLong()).minusDays(1)
            TreatmentType.OPEN_ENDED -> null
        }
    }

    fun unitForType(treatmentType: TreatmentType): DurationUnit = when (treatmentType) {
        TreatmentType.FIXED_DAYS -> DurationUnit.DAYS
        TreatmentType.FIXED_WEEKS -> DurationUnit.WEEKS
        TreatmentType.FIXED_MONTHS -> DurationUnit.MONTHS
        TreatmentType.OPEN_ENDED -> DurationUnit.NONE
    }

    fun calculateProgress(
        startDate: LocalDate,
        endDate: LocalDate?,
        today: LocalDate = LocalDate.now()
    ): TreatmentProgress {
        if (today.isBefore(startDate)) {
            val totalDays = endDate?.let {
                (ChronoUnit.DAYS.between(startDate, it).toInt() + 1).coerceAtLeast(1)
            }
            return TreatmentProgress(
                totalDays = totalDays,
                elapsedDays = 0,
                remainingDays = totalDays,
                progressFraction = 0f,
                isBeforeStart = true,
                isPastEnd = false
            )
        }

        if (endDate == null) {
            val elapsed = (ChronoUnit.DAYS.between(startDate, today).toInt() + 1).coerceAtLeast(1)
            return TreatmentProgress(
                totalDays = null,
                elapsedDays = elapsed,
                remainingDays = null,
                progressFraction = 0f,
                isBeforeStart = false,
                isPastEnd = false
            )
        }

        val totalDays = (ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1).coerceAtLeast(1)
        return if (today.isAfter(endDate)) {
            TreatmentProgress(
                totalDays = totalDays,
                elapsedDays = totalDays,
                remainingDays = 0,
                progressFraction = 1f,
                isBeforeStart = false,
                isPastEnd = true
            )
        } else {
            val elapsed = (ChronoUnit.DAYS.between(startDate, today).toInt() + 1)
                .coerceIn(1, totalDays)
            val remaining = (totalDays - elapsed).coerceAtLeast(0)
            TreatmentProgress(
                totalDays = totalDays,
                elapsedDays = elapsed,
                remainingDays = remaining,
                progressFraction = elapsed.toFloat() / totalDays.toFloat(),
                isBeforeStart = false,
                isPastEnd = false
            )
        }
    }

    /**
     * Checks whether a medication should produce scheduled doses on a given calendar date.
     * Paused, completed, or archived medications never generate new scheduled doses.
     */
    fun isScheduledOnDate(medication: Medication, date: LocalDate): Boolean {
        if (medication.isArchived) return false
        if (medication.status != TreatmentStatus.ACTIVE) return false
        if (date.isBefore(medication.startDate)) return false
        val end = medication.endDate
        if (end != null && date.isAfter(end)) return false
        return medication.schedules.any { it.enabled }
    }

    /**
     * Returns true if an active fixed-duration treatment has finished strictly before [today].
     */
    fun shouldAutoComplete(medication: Medication, today: LocalDate = LocalDate.now()): Boolean {
        if (medication.isArchived || medication.status != TreatmentStatus.ACTIVE) return false
        val end = medication.endDate ?: return false
        return today.isAfter(end)
    }

    /**
     * Calculates inclusive calendar day count between start and end date.
     */
    fun totalDaysInclusive(startDate: LocalDate, endDate: LocalDate?): Int? {
        if (endDate == null) return null
        return (ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1).coerceAtLeast(1)
    }
}
