package com.eyecare.app.domain.repository

import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.Medication
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.model.TreatmentStatus
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalDateTime

interface MedicationRepository {
    fun observeActiveMedications(): Flow<List<Medication>>
    fun observeAllMedications(includeArchived: Boolean = false): Flow<List<Medication>>
    fun observeMedicationById(id: String): Flow<Medication?>
    suspend fun getMedicationById(id: String): Medication?
    suspend fun getAllActiveMedications(): List<Medication>

    fun observeDosesForDate(date: LocalDate): Flow<List<MedicationDose>>
    fun observeDosesInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<MedicationDose>>
    fun observeAllDoses(): Flow<List<MedicationDose>>
    fun observeDosesForMedication(medicationId: String): Flow<List<MedicationDose>>
    suspend fun getDoseById(doseId: String): MedicationDose?
    suspend fun getUpcomingDosesAfter(after: LocalDateTime): List<MedicationDose>

    suspend fun saveMedication(medication: Medication)
    suspend fun updateMedicationStatus(medicationId: String, status: TreatmentStatus)
    suspend fun deleteMedication(medicationId: String, keepHistory: Boolean)

    suspend fun updateDoseStatus(
        doseId: String,
        status: DoseStatus,
        completionDateTime: LocalDateTime?
    )

    suspend fun undoDoseStatus(doseId: String)
    suspend fun markDoseTakenBySchedule(medicationId: String, scheduledDateTime: LocalDateTime)

    suspend fun generateDosesForDateRange(startDate: LocalDate, endDate: LocalDate)
    suspend fun generateDosesForMedication(medication: Medication, startDate: LocalDate, endDate: LocalDate)
    suspend fun performMaintenance(today: LocalDate = LocalDate.now(), missedGraceMinutes: Int = 60)

    suspend fun clearAllHistory()
    suspend fun clearAllData()
}
