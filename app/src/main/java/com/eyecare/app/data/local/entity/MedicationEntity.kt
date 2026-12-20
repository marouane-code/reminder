package com.eyecare.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medications")
data class MedicationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val imageUri: String?,
    val colorHex: String,
    val dosesPerDay: Int,
    val startDate: String,
    val endDate: String?,
    val durationValue: Int?,
    val durationUnit: String,
    val treatmentType: String,
    val status: String,
    val isArchived: Boolean = false,
    val createdAt: String,
    val updatedAt: String
)
