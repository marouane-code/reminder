package com.eyecare.app.data.mapper

import com.eyecare.app.data.local.entity.MedicationDoseEntity
import com.eyecare.app.data.local.entity.MedicationEntity
import com.eyecare.app.data.local.entity.MedicationScheduleEntity
import com.eyecare.app.data.local.relation.DoseWithMedication
import com.eyecare.app.data.local.relation.MedicationWithSchedules
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.DurationUnit
import com.eyecare.app.domain.model.Medication
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.model.MedicationSchedule
import com.eyecare.app.domain.model.TreatmentStatus
import com.eyecare.app.domain.model.TreatmentType
import com.eyecare.app.domain.util.DateTimeUtils

fun MedicationWithSchedules.toDomain(): Medication {
    val entity = medication
    return Medication(
        id = entity.id,
        name = entity.name,
        description = entity.description,
        imageUri = entity.imageUri,
        colorHex = entity.colorHex,
        dosesPerDay = entity.dosesPerDay,
        startDate = DateTimeUtils.parseIsoDate(entity.startDate),
        endDate = entity.endDate?.let { DateTimeUtils.parseIsoDate(it) },
        durationValue = entity.durationValue,
        durationUnit = runCatching { DurationUnit.valueOf(entity.durationUnit) }
            .getOrDefault(DurationUnit.DAYS),
        treatmentType = runCatching { TreatmentType.valueOf(entity.treatmentType) }
            .getOrDefault(TreatmentType.OPEN_ENDED),
        status = runCatching { TreatmentStatus.valueOf(entity.status) }
            .getOrDefault(TreatmentStatus.ACTIVE),
        isArchived = entity.isArchived,
        createdAt = DateTimeUtils.parseIsoDateTime(entity.createdAt),
        updatedAt = DateTimeUtils.parseIsoDateTime(entity.updatedAt),
        schedules = schedules
            .sortedWith(compareBy({ it.doseIndex }, { it.reminderTime }))
            .map { it.toDomain() }
    )
}

fun MedicationScheduleEntity.toDomain(): MedicationSchedule {
    return MedicationSchedule(
        id = id,
        medicationId = medicationId,
        doseIndex = doseIndex,
        reminderTime = DateTimeUtils.parseIsoTime(reminderTime),
        enabled = enabled
    )
}

fun Medication.toEntity(): MedicationEntity {
    return MedicationEntity(
        id = id,
        name = name.trim(),
        description = description.trim(),
        imageUri = imageUri,
        colorHex = colorHex,
        dosesPerDay = dosesPerDay,
        startDate = DateTimeUtils.toIsoDate(startDate),
        endDate = endDate?.let { DateTimeUtils.toIsoDate(it) },
        durationValue = durationValue,
        durationUnit = durationUnit.name,
        treatmentType = treatmentType.name,
        status = status.name,
        isArchived = isArchived,
        createdAt = DateTimeUtils.toIsoDateTime(createdAt),
        updatedAt = DateTimeUtils.toIsoDateTime(updatedAt)
    )
}

fun MedicationSchedule.toEntity(medicationId: String): MedicationScheduleEntity {
    return MedicationScheduleEntity(
        id = id,
        medicationId = medicationId,
        doseIndex = doseIndex,
        reminderTime = DateTimeUtils.toIsoTime(reminderTime),
        enabled = enabled
    )
}

fun DoseWithMedication.toDomain(): MedicationDose {
    val med = medication
    return MedicationDose(
        id = dose.id,
        medicationId = dose.medicationId,
        scheduleId = dose.scheduleId,
        scheduledDateTime = DateTimeUtils.parseIsoDateTime(dose.scheduledDateTime),
        completionDateTime = dose.completionDateTime?.let { DateTimeUtils.parseIsoDateTime(it) },
        status = runCatching { DoseStatus.valueOf(dose.status) }
            .getOrDefault(DoseStatus.UPCOMING),
        medicationName = med?.name ?: "Deleted medication",
        medicationDescription = med?.description.orEmpty(),
        medicationImageUri = med?.imageUri,
        medicationColorHex = med?.colorHex ?: "#0D7C7B",
        medicationStatus = med?.let {
            runCatching { TreatmentStatus.valueOf(it.status) }.getOrDefault(TreatmentStatus.ACTIVE)
        } ?: TreatmentStatus.COMPLETED,
        medicationIsArchived = med?.isArchived ?: true
    )
}

fun MedicationDose.toEntity(): MedicationDoseEntity {
    return MedicationDoseEntity(
        id = id,
        medicationId = medicationId,
        scheduleId = scheduleId,
        scheduledDateTime = DateTimeUtils.toIsoDateTime(scheduledDateTime),
        completionDateTime = completionDateTime?.let { DateTimeUtils.toIsoDateTime(it) },
        status = status.name
    )
}
