package com.eyecare.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.eyecare.app.data.local.entity.MedicationEntity
import com.eyecare.app.data.local.relation.MedicationWithSchedules
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicationDao {

    @Transaction
    @Query("SELECT * FROM medications WHERE isArchived = 0 AND status = 'ACTIVE' ORDER BY name COLLATE NOCASE ASC")
    fun observeActiveMedications(): Flow<List<MedicationWithSchedules>>

    @Transaction
    @Query("SELECT * FROM medications WHERE isArchived = 0 ORDER BY CASE status WHEN 'ACTIVE' THEN 0 WHEN 'PAUSED' THEN 1 ELSE 2 END, name COLLATE NOCASE ASC")
    fun observeAllNonArchived(): Flow<List<MedicationWithSchedules>>

    @Transaction
    @Query("SELECT * FROM medications ORDER BY isArchived ASC, CASE status WHEN 'ACTIVE' THEN 0 WHEN 'PAUSED' THEN 1 ELSE 2 END, name COLLATE NOCASE ASC")
    fun observeAllIncludingArchived(): Flow<List<MedicationWithSchedules>>

    @Transaction
    @Query("SELECT * FROM medications WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<MedicationWithSchedules?>

    @Transaction
    @Query("SELECT * FROM medications WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MedicationWithSchedules?

    @Transaction
    @Query("SELECT * FROM medications WHERE isArchived = 0 AND status = 'ACTIVE'")
    suspend fun getAllActive(): List<MedicationWithSchedules>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(medication: MedicationEntity)

    @Update
    suspend fun update(medication: MedicationEntity)

    @Query("UPDATE medications SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAt: String)

    @Query("UPDATE medications SET isArchived = 1, status = 'COMPLETED', updatedAt = :updatedAt WHERE id = :id")
    suspend fun archiveMedication(id: String, updatedAt: String)

    @Query("DELETE FROM medications WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM medications WHERE isArchived = 1")
    suspend fun deleteArchivedMedications()

    @Query("DELETE FROM medications")
    suspend fun deleteAll()
}
