package com.eyecare.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.eyecare.app.data.local.entity.MedicationScheduleEntity

@Dao
interface ScheduleDao {

    @Query("SELECT * FROM medication_schedules WHERE medicationId = :medicationId ORDER BY doseIndex ASC, reminderTime ASC")
    suspend fun getByMedicationId(medicationId: String): List<MedicationScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(schedules: List<MedicationScheduleEntity>)

    @Query("DELETE FROM medication_schedules WHERE medicationId = :medicationId")
    suspend fun deleteByMedicationId(medicationId: String)
}
