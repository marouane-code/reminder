package com.eyecare.app.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.eyecare.app.data.local.entity.MedicationDoseEntity
import com.eyecare.app.data.local.entity.MedicationEntity

data class DoseWithMedication(
    @Embedded val dose: MedicationDoseEntity,
    @Relation(
        parentColumn = "medicationId",
        entityColumn = "id"
    )
    val medication: MedicationEntity?
)
