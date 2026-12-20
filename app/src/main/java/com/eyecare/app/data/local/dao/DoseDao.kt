package com.eyecare.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.eyecare.app.data.local.entity.MedicationDoseEntity
import com.eyecare.app.data.local.relation.DoseWithMedication
import kotlinx.coroutines.flow.Flow

@Dao
interface DoseDao {

    @Transaction
    @Query(
        "SELECT * FROM medication_doses " +
            "WHERE scheduledDateTime >= :startIso AND scheduledDateTime <= :endIso " +
            "ORDER BY scheduledDateTime ASC"
    )
    fun observeDosesInRange(startIso: String, endIso: String): Flow<List<DoseWithMedication>>

    @Transaction
    @Query("SELECT * FROM medication_doses ORDER BY scheduledDateTime DESC")
    fun observeAllDoses(): Flow<List<DoseWithMedication>>

    @Transaction
    @Query(
        "SELECT * FROM medication_doses " +
            "WHERE medicationId = :medicationId " +
            "ORDER BY scheduledDateTime DESC"
    )
    fun observeDosesForMedication(medicationId: String): Flow<List<DoseWithMedication>>

    @Transaction
    @Query("SELECT * FROM medication_doses WHERE id = :doseId LIMIT 1")
    suspend fun getDoseById(doseId: String): DoseWithMedication?

    @Transaction
    @Query(
        "SELECT * FROM medication_doses " +
            "WHERE medicationId = :medicationId AND scheduledDateTime = :scheduledIso LIMIT 1"
    )
    suspend fun getDoseByMedicationAndTime(
        medicationId: String,
        scheduledIso: String
    ): DoseWithMedication?

    @Transaction
    @Query(
        "SELECT * FROM medication_doses " +
            "WHERE status = 'UPCOMING' AND scheduledDateTime >= :afterIso " +
            "ORDER BY scheduledDateTime ASC"
    )
    suspend fun getUpcomingDosesAfter(afterIso: String): List<DoseWithMedication>

    @Query(
        "SELECT * FROM medication_doses " +
            "WHERE status = 'UPCOMING' AND scheduledDateTime < :cutoffIso"
    )
    suspend fun getOverdueUpcomingDoses(cutoffIso: String): List<MedicationDoseEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(doses: List<MedicationDoseEntity>)

    @Query(
        "UPDATE medication_doses " +
            "SET status = :status, completionDateTime = :completionDateTime " +
            "WHERE id = :doseId"
    )
    suspend fun updateDoseStatus(
        doseId: String,
        status: String,
        completionDateTime: String?
    )

    @Query(
        "UPDATE medication_doses " +
            "SET status = 'MISSED', completionDateTime = NULL " +
            "WHERE status = 'UPCOMING' AND scheduledDateTime < :cutoffIso"
    )
    suspend fun markOverdueAsMissed(cutoffIso: String): Int

    @Query(
        "DELETE FROM medication_doses " +
            "WHERE medicationId = :medicationId AND status = 'UPCOMING' AND scheduledDateTime >= :fromIso"
    )
    suspend fun deleteFutureUpcomingForMedication(medicationId: String, fromIso: String)

    @Query("DELETE FROM medication_doses")
    suspend fun deleteAll()
}
