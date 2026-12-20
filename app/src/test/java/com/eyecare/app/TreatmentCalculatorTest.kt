package com.eyecare.app

import com.eyecare.app.domain.model.Medication
import com.eyecare.app.domain.model.MedicationSchedule
import com.eyecare.app.domain.model.TreatmentStatus
import com.eyecare.app.domain.model.TreatmentType
import com.eyecare.app.domain.util.TreatmentCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TreatmentCalculatorTest {

    @Test
    fun fixedDaysCalculatesInclusiveEndDate() {
        val start = LocalDate.of(2026, 12, 1)
        assertEquals(
            LocalDate.of(2026, 12, 1),
            TreatmentCalculator.calculateEndDate(start, TreatmentType.FIXED_DAYS, 1)
        )
        assertEquals(
            LocalDate.of(2026, 12, 7),
            TreatmentCalculator.calculateEndDate(start, TreatmentType.FIXED_DAYS, 7)
        )
    }

    @Test
    fun fixedWeeksAndMonthsCalculateInclusiveEndDate() {
        val start = LocalDate.of(2026, 1, 1)
        assertEquals(
            LocalDate.of(2026, 1, 14),
            TreatmentCalculator.calculateEndDate(start, TreatmentType.FIXED_WEEKS, 2)
        )
        assertEquals(
            LocalDate.of(2026, 1, 31),
            TreatmentCalculator.calculateEndDate(start, TreatmentType.FIXED_MONTHS, 1)
        )
    }

    @Test
    fun openEndedReturnsNullEndDate() {
        val start = LocalDate.of(2026, 5, 10)
        assertNull(TreatmentCalculator.calculateEndDate(start, TreatmentType.OPEN_ENDED, 30))
        assertNull(TreatmentCalculator.calculateEndDate(start, TreatmentType.FIXED_DAYS, 0))
    }

    @Test
    fun progressCalculatesBeforeDuringAndAfterTreatment() {
        val start = LocalDate.of(2026, 12, 1)
        val end = LocalDate.of(2026, 12, 10)

        val before = TreatmentCalculator.calculateProgress(start, end, LocalDate.of(2026, 11, 29))
        assertTrue(before.isBeforeStart)
        assertEquals(0, before.elapsedDays)
        assertEquals(10, before.remainingDays)
        assertEquals(0f, before.progressFraction, 0.001f)

        val during = TreatmentCalculator.calculateProgress(start, end, LocalDate.of(2026, 12, 4))
        assertFalse(during.isBeforeStart)
        assertFalse(during.isPastEnd)
        assertEquals(4, during.elapsedDays)
        assertEquals(6, during.remainingDays)
        assertEquals(0.4f, during.progressFraction, 0.001f)

        val after = TreatmentCalculator.calculateProgress(start, end, LocalDate.of(2026, 12, 15))
        assertTrue(after.isPastEnd)
        assertEquals(10, after.elapsedDays)
        assertEquals(0, after.remainingDays)
        assertEquals(1f, after.progressFraction, 0.001f)
    }

    @Test
    fun scheduledCheckRespectsStatusArchivedAndDates() {
        val med = Medication(
            name = "Test Drops",
            startDate = LocalDate.of(2026, 12, 1),
            endDate = LocalDate.of(2026, 12, 10),
            status = TreatmentStatus.ACTIVE,
            schedules = listOf(MedicationSchedule(reminderTime = LocalTime.of(8, 0)))
        )

        assertTrue(TreatmentCalculator.isScheduledOnDate(med, LocalDate.of(2026, 12, 5)))
        assertFalse(TreatmentCalculator.isScheduledOnDate(med, LocalDate.of(2026, 11, 30)))
        assertFalse(TreatmentCalculator.isScheduledOnDate(med, LocalDate.of(2026, 12, 11)))
        assertFalse(
            TreatmentCalculator.isScheduledOnDate(
                med.copy(status = TreatmentStatus.PAUSED),
                LocalDate.of(2026, 12, 5)
            )
        )
        assertFalse(
            TreatmentCalculator.isScheduledOnDate(
                med.copy(isArchived = true),
                LocalDate.of(2026, 12, 5)
            )
        )
        assertTrue(TreatmentCalculator.shouldAutoComplete(med, LocalDate.of(2026, 12, 11)))
        assertFalse(TreatmentCalculator.shouldAutoComplete(med, LocalDate.of(2026, 12, 10)))
    }
}
