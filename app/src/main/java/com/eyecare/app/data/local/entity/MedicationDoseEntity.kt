package com.eyecare.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "medication_doses",
    foreignKeys = [
        ForeignKey(
            entity = MedicationEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("medicationId"),
        Index("scheduledDateTime"),
        Index(value = ["medicationId", "scheduledDateTime"], unique = true)
    ]
)
data class MedicationDoseEntity(
    @PrimaryKey val id: String,
    val medicationId: String,
    val scheduleId: String?,
    val scheduledDateTime: String,
    val completionDateTime: String?,
    val status: String
)
