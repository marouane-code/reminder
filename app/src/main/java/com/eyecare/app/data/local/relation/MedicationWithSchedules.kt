package com.eyecare.app.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.eyecare.app.data.local.entity.MedicationEntity
import com.eyecare.app.data.local.entity.MedicationScheduleEntity

data class MedicationWithSchedules(
    @Embedded val medication: MedicationEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "medicationId"
    )
    val schedules: List<MedicationScheduleEntity>
)
