package com.eyecare.app.data.repository

import androidx.room.withTransaction
import com.eyecare.app.data.local.EyeCareDatabase
import com.eyecare.app.data.local.entity.MedicationDoseEntity
import com.eyecare.app.data.mapper.toDomain
import com.eyecare.app.data.mapper.toEntity
import com.eyecare.app.data.media.ImageStorageManager
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.Medication
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.model.TreatmentStatus
import com.eyecare.app.domain.repository.MedicationRepository
import com.eyecare.app.domain.util.DateTimeUtils
import com.eyecare.app.domain.util.TreatmentCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID

fun interface ReminderSyncCallback {
    suspend fun onMedicationChanged()
}

class MedicationRepositoryImpl(
    private val database: EyeCareDatabase,
    private val imageStorageManager: ImageStorageManager,
    private val onReminderSyncRequested: ReminderSyncCallback
) : MedicationRepository {

    private val medicationDao = database.medicationDao()
    private val scheduleDao = database.scheduleDao()
    private val doseDao = database.doseDao()

    override fun observeActiveMedications(): Flow<List<Medication>> =
        medicationDao.observeActiveMedications().map { list -> list.map { it.toDomain() } }

    override fun observeAllMedications(includeArchived: Boolean): Flow<List<Medication>> {
        val flow = if (includeArchived) {
            medicationDao.observeAllIncludingArchived()
        } else {
            medicationDao.observeAllNonArchived()
        }
        return flow.map { list -> list.map { it.toDomain() } }
    }

    override fun observeMedicationById(id: String): Flow<Medication?> =
        medicationDao.observeById(id).map { it?.toDomain() }

    override suspend fun getMedicationById(id: String): Medication? =
        medicationDao.getById(id)?.toDomain()

    override suspend fun getAllActiveMedications(): List<Medication> =
        medicationDao.getAllActive().map { it.toDomain() }

    override fun observeDosesForDate(date: LocalDate): Flow<List<MedicationDose>> =
        observeDosesInRange(date, date)

    override fun observeDosesInRange(
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<MedicationDose>> {
        val startIso = DateTimeUtils.toIsoDateTime(startDate.atStartOfDay())
        val endIso = DateTimeUtils.toIsoDateTime(endDate.atTime(LocalTime.of(23, 59, 59)))
        return doseDao.observeDosesInRange(startIso, endIso).map { list -> list.map { it.toDomain() } }
    }

    override fun observeAllDoses(): Flow<List<MedicationDose>> =
        doseDao.observeAllDoses().map { list -> list.map { it.toDomain() } }

    override fun observeDosesForMedication(medicationId: String): Flow<List<MedicationDose>> =
        doseDao.observeDosesForMedication(medicationId).map { list -> list.map { it.toDomain() } }

    override suspend fun getDoseById(doseId: String): MedicationDose? =
        doseDao.getDoseById(doseId)?.toDomain()

    override suspend fun getUpcomingDosesAfter(after: LocalDateTime): List<MedicationDose> =
        doseDao.getUpcomingDosesAfter(DateTimeUtils.toIsoDateTime(after)).map { it.toDomain() }

    override suspend fun saveMedication(medication: Medication) {
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val existing = medicationDao.getById(medication.id)?.toDomain()
        val normalizedSchedules = medication.schedules
            .sortedBy { it.reminderTime }
            .mapIndexed { idx, sched ->
                sched.copy(
                    id = sched.id.ifBlank { UUID.randomUUID().toString() },
                    medicationId = medication.id,
                    doseIndex = idx
                )
            }

        val updatedMedication = medication.copy(
            dosesPerDay = normalizedSchedules.size.coerceAtLeast(1),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            schedules = normalizedSchedules
        )

        database.withTransaction {
            medicationDao.upsert(updatedMedication.toEntity())
            scheduleDao.deleteByMedicationId(updatedMedication.id)
            scheduleDao.insertAll(normalizedSchedules.map { it.toEntity(updatedMedication.id) })

            // Remove upcoming future doses so edited times/dates take effect immediately
            // while preserving all past TAKEN / MISSED / SKIPPED records.
            doseDao.deleteFutureUpcomingForMedication(
                medicationId = updatedMedication.id,
                fromIso = DateTimeUtils.toIsoDateTime(now.minusMinutes(1))
            )

            if (updatedMedication.status == TreatmentStatus.ACTIVE && !updatedMedication.isArchived) {
                val rangeStart = maxOf(updatedMedication.startDate, today)
                val rangeEnd = today.plusDays(14)
                if (!rangeStart.isAfter(rangeEnd)) {
                    generateDosesForMedicationInternal(updatedMedication, rangeStart, rangeEnd)
                }
            }
        }

        // Clean up replaced local image if it changed
        if (existing?.imageUri != null && existing.imageUri != updatedMedication.imageUri) {
            imageStorageManager.deleteLocalImageIfOwned(existing.imageUri)
        }

        onReminderSyncRequested.onMedicationChanged()
    }

    override suspend fun updateMedicationStatus(medicationId: String, status: TreatmentStatus) {
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        database.withTransaction {
            medicationDao.updateStatus(
                id = medicationId,
                status = status.name,
                updatedAt = DateTimeUtils.toIsoDateTime(now)
            )
            if (status == TreatmentStatus.PAUSED || status == TreatmentStatus.COMPLETED) {
                doseDao.deleteFutureUpcomingForMedication(
                    medicationId = medicationId,
                    fromIso = DateTimeUtils.toIsoDateTime(now)
                )
            } else if (status == TreatmentStatus.ACTIVE) {
                val med = medicationDao.getById(medicationId)?.toDomain()
                if (med != null && !med.isArchived) {
                    val rangeStart = maxOf(med.startDate, today)
                    val rangeEnd = today.plusDays(14)
                    if (!rangeStart.isAfter(rangeEnd)) {
                        generateDosesForMedicationInternal(med, rangeStart, rangeEnd)
                    }
                }
            }
        }
        onReminderSyncRequested.onMedicationChanged()
    }

    override suspend fun deleteMedication(medicationId: String, keepHistory: Boolean) {
        val now = LocalDateTime.now()
        val existingImage = medicationDao.getById(medicationId)?.medication?.imageUri
        database.withTransaction {
            if (keepHistory) {
                medicationDao.archiveMedication(
                    id = medicationId,
                    updatedAt = DateTimeUtils.toIsoDateTime(now)
                )
                doseDao.deleteFutureUpcomingForMedication(
                    medicationId = medicationId,
                    fromIso = DateTimeUtils.toIsoDateTime(now)
                )
            } else {
                medicationDao.deleteById(medicationId)
            }
        }
        if (!keepHistory) {
            imageStorageManager.deleteLocalImageIfOwned(existingImage)
        }
        onReminderSyncRequested.onMedicationChanged()
    }

    override suspend fun updateDoseStatus(
        doseId: String,
        status: DoseStatus,
        completionDateTime: LocalDateTime?
    ) {
        val completionIso = if (status == DoseStatus.TAKEN) {
            DateTimeUtils.toIsoDateTime(completionDateTime ?: LocalDateTime.now())
        } else {
            null
        }
        doseDao.updateDoseStatus(
            doseId = doseId,
            status = status.name,
            completionDateTime = completionIso
        )
        onReminderSyncRequested.onMedicationChanged()
    }

    override suspend fun undoDoseStatus(doseId: String) {
        val dose = doseDao.getDoseById(doseId)?.toDomain() ?: return
        val now = LocalDateTime.now()
        val restoredStatus = if (dose.scheduledDateTime.isAfter(now)) {
            DoseStatus.UPCOMING
        } else {
            // Keep as UPCOMING only if still within the same day window, otherwise mark MISSED
            // Never automatically mark as TAKEN.
            if (dose.scheduledDateTime.isAfter(now.minusHours(1))) {
                DoseStatus.UPCOMING
            } else {
                DoseStatus.MISSED
            }
        }
        doseDao.updateDoseStatus(
            doseId = doseId,
            status = restoredStatus.name,
            completionDateTime = null
        )
        onReminderSyncRequested.onMedicationChanged()
    }

    override suspend fun markDoseTakenBySchedule(
        medicationId: String,
        scheduledDateTime: LocalDateTime
    ) {
        val scheduledIso = DateTimeUtils.toIsoDateTime(scheduledDateTime)
        val existing = doseDao.getDoseByMedicationAndTime(medicationId, scheduledIso)
        if (existing != null) {
            updateDoseStatus(existing.dose.id, DoseStatus.TAKEN, LocalDateTime.now())
        }
    }

    override suspend fun generateDosesForDateRange(startDate: LocalDate, endDate: LocalDate) {
        if (endDate.isBefore(startDate)) return
        val activeMeds = medicationDao.getAllActive().map { it.toDomain() }
        val toInsert = mutableListOf<MedicationDoseEntity>()
        for (med in activeMeds) {
            toInsert.addAll(buildDoseEntities(med, startDate, endDate))
        }
        if (toInsert.isNotEmpty()) {
            doseDao.insertIgnore(toInsert)
        }
    }

    override suspend fun generateDosesForMedication(
        medication: Medication,
        startDate: LocalDate,
        endDate: LocalDate
    ) {
        generateDosesForMedicationInternal(medication, startDate, endDate)
    }

    private suspend fun generateDosesForMedicationInternal(
        medication: Medication,
        startDate: LocalDate,
        endDate: LocalDate
    ) {
        val entities = buildDoseEntities(medication, startDate, endDate)
        if (entities.isNotEmpty()) {
            doseDao.insertIgnore(entities)
        }
    }

    private fun buildDoseEntities(
        medication: Medication,
        startDate: LocalDate,
        endDate: LocalDate
    ): List<MedicationDoseEntity> {
        if (medication.isArchived || medication.status != TreatmentStatus.ACTIVE) return emptyList()
        val enabledSchedules = medication.schedules.filter { it.enabled }
        if (enabledSchedules.isEmpty()) return emptyList()

        val entities = mutableListOf<MedicationDoseEntity>()
        var cursor = maxOf(startDate, medication.startDate)
        val effectiveEnd = medication.endDate?.let { minOf(endDate, it) } ?: endDate

        while (!cursor.isAfter(effectiveEnd)) {
            if (TreatmentCalculator.isScheduledOnDate(medication, cursor)) {
                for (schedule in enabledSchedules) {
                    val scheduledDateTime = LocalDateTime.of(cursor, schedule.reminderTime)
                    entities.add(
                        MedicationDoseEntity(
                            id = UUID.randomUUID().toString(),
                            medicationId = medication.id,
                            scheduleId = schedule.id,
                            scheduledDateTime = DateTimeUtils.toIsoDateTime(scheduledDateTime),
                            completionDateTime = null,
                            status = DoseStatus.UPCOMING.name
                        )
                    )
                }
            }
            cursor = cursor.plusDays(1)
        }
        return entities
    }

    override suspend fun performMaintenance(today: LocalDate, missedGraceMinutes: Int) {
        val now = LocalDateTime.now()
        database.withTransaction {
            val activeMeds = medicationDao.getAllActive().map { it.toDomain() }

            // 1. Auto-complete treatments whose inclusive endDate has passed.
            for (med in activeMeds) {
                if (TreatmentCalculator.shouldAutoComplete(med, today)) {
                    medicationDao.updateStatus(
                        id = med.id,
                        status = TreatmentStatus.COMPLETED.name,
                        updatedAt = DateTimeUtils.toIsoDateTime(now)
                    )
                    doseDao.deleteFutureUpcomingForMedication(
                        medicationId = med.id,
                        fromIso = DateTimeUtils.toIsoDateTime(now)
                    )
                }
            }

            // 2. Ensure dose rows exist for today through the next 14 days for active medications.
            val refreshedActive = medicationDao.getAllActive().map { it.toDomain() }
            val entities = mutableListOf<MedicationDoseEntity>()
            for (med in refreshedActive) {
                entities.addAll(buildDoseEntities(med, today, today.plusDays(14)))
            }
            if (entities.isNotEmpty()) {
                doseDao.insertIgnore(entities)
            }

            // 3. Mark overdue UPCOMING doses as MISSED (never automatically mark as TAKEN).
            val cutoff = now.minusMinutes(missedGraceMinutes.toLong())
            doseDao.markOverdueAsMissed(DateTimeUtils.toIsoDateTime(cutoff))
        }
    }

    override suspend fun clearAllHistory() {
        database.withTransaction {
            doseDao.deleteAll()
            medicationDao.deleteArchivedMedications()
        }
    }

    override suspend fun clearAllData() {
        database.withTransaction {
            doseDao.deleteAll()
            medicationDao.deleteAll()
        }
        imageStorageManager.clearAllImages()
        onReminderSyncRequested.onMedicationChanged()
    }
}
