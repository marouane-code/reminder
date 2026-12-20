package com.eyecare.app

import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.util.AdherenceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class AdherenceCalculatorTest {

    private fun doseAt(dateTime: LocalDateTime, status: DoseStatus): MedicationDose =
        MedicationDose(
            medicationId = "med-1",
            scheduledDateTime = dateTime,
            status = status
        )

    @Test
    fun summarizesStatusesAndPercentagesAccurately() {
        val base = LocalDateTime.of(2026, 12, 20, 8, 0)
        val doses = listOf(
            doseAt(base, DoseStatus.TAKEN),
            doseAt(base.plusHours(4), DoseStatus.TAKEN),
            doseAt(base.plusHours(8), DoseStatus.MISSED),
            doseAt(base.plusHours(12), DoseStatus.SKIPPED),
            doseAt(base.plusHours(16), DoseStatus.UPCOMING)
        )

        val summary = AdherenceCalculator.summarize(doses)
        assertEquals(5, summary.totalScheduled)
        assertEquals(2, summary.takenCount)
        assertEquals(1, summary.missedCount)
        assertEquals(1, summary.skippedCount)
        assertEquals(1, summary.upcomingCount)
        assertEquals(40f, summary.adherencePercent, 0.01f)
        assertEquals(50f, AdherenceCalculator.resolvedAdherencePercent(doses), 0.01f)
    }

    @Test
    fun findsNextUpcomingDoseAndFormatsCountdown() {
        val now = LocalDateTime.of(2026, 12, 20, 10, 0, 0)
        val doses = listOf(
            doseAt(now.minusHours(2), DoseStatus.TAKEN),
            doseAt(now.plusMinutes(90).plusSeconds(15), DoseStatus.UPCOMING),
            doseAt(now.plusHours(5), DoseStatus.UPCOMING)
        )

        val next = AdherenceCalculator.findNextUpcomingDose(doses, now)
        assertEquals(now.plusMinutes(90).plusSeconds(15), next?.scheduledDateTime)
        assertEquals("01:30:15", AdherenceCalculator.formatCountdown(now, next!!.scheduledDateTime))
        assertNull(AdherenceCalculator.findNextUpcomingDose(emptyList(), now))
    }

    @Test
    fun groupsByDateAcrossRangeWithEmptyDays() {
        val start = LocalDate.of(2026, 12, 18)
        val end = LocalDate.of(2026, 12, 20)
        val doses = listOf(
            doseAt(LocalDateTime.of(2026, 12, 18, 9, 0), DoseStatus.TAKEN),
            doseAt(LocalDateTime.of(2026, 12, 20, 9, 0), DoseStatus.MISSED)
        )

        val points = AdherenceCalculator.groupByDate(doses, start, end)
        assertEquals(3, points.size)
        assertEquals(1, points[0].taken)
        assertEquals(0, points[1].total)
        assertEquals(1, points[2].missed)
    }
}
