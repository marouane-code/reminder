package com.eyecare.app.ui.screens.medicationform

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eyecare.app.data.media.ImageStorageManager
import com.eyecare.app.domain.model.AppSettings
import com.eyecare.app.domain.model.Medication
import com.eyecare.app.domain.model.MedicationSchedule
import com.eyecare.app.domain.model.TreatmentStatus
import com.eyecare.app.domain.model.TreatmentType
import com.eyecare.app.domain.repository.MedicationRepository
import com.eyecare.app.domain.repository.SettingsRepository
import com.eyecare.app.domain.util.ColorUtils
import com.eyecare.app.domain.util.TreatmentCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class DoseTimeEntry(
    val id: String = UUID.randomUUID().toString(),
    val time: LocalTime,
    val enabled: Boolean = true
)

data class MedicationFormUiState(
    val isEditMode: Boolean = false,
    val medicationId: String = UUID.randomUUID().toString(),
    val name: String = "",
    val description: String = "",
    val imageUri: String? = null,
    val colorHex: String = ColorUtils.defaultPaletteHex.first(),
    val dosesPerDay: Int = 1,
    val doseTimes: List<DoseTimeEntry> = listOf(DoseTimeEntry(time = LocalTime.of(8, 0))),
    val startDate: LocalDate = LocalDate.now(),
    val treatmentType: TreatmentType = TreatmentType.FIXED_DAYS,
    val durationValueText: String = "14",
    val endDate: LocalDate? = TreatmentCalculator.calculateEndDate(
        LocalDate.now(),
        TreatmentType.FIXED_DAYS,
        14
    ),
    val endDateManuallyEdited: Boolean = false,
    val status: TreatmentStatus = TreatmentStatus.ACTIVE,
    val use24HourTime: Boolean = false,
    val isSaving: Boolean = false,
    val isLoading: Boolean = false,
    val isProcessingImage: Boolean = false,
    val validationError: String? = null,
    val savedSuccessfully: Boolean = false
)

class MedicationFormViewModel(
    private val editingMedicationId: String?,
    private val medicationRepository: MedicationRepository,
    private val settingsRepository: SettingsRepository,
    private val imageStorageManager: ImageStorageManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MedicationFormUiState(
            isEditMode = !editingMedicationId.isNullOrBlank(),
            isLoading = !editingMedicationId.isNullOrBlank()
        )
    )
    val uiState: StateFlow<MedicationFormUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val settings: AppSettings = settingsRepository.settings.first()
            _uiState.update { it.copy(use24HourTime = settings.use24HourTime) }

            if (!editingMedicationId.isNullOrBlank()) {
                val med = medicationRepository.getMedicationById(editingMedicationId)
                if (med != null) {
                    val entries = if (med.schedules.isNotEmpty()) {
                        med.schedules.map {
                            DoseTimeEntry(id = it.id, time = it.reminderTime, enabled = it.enabled)
                        }
                    } else {
                        listOf(DoseTimeEntry(time = LocalTime.of(8, 0)))
                    }
                    val computedEnd = TreatmentCalculator.calculateEndDate(
                        med.startDate,
                        med.treatmentType,
                        med.durationValue
                    )
                    _uiState.update {
                        it.copy(
                            medicationId = med.id,
                            name = med.name,
                            description = med.description,
                            imageUri = med.imageUri,
                            colorHex = med.colorHex,
                            dosesPerDay = entries.size,
                            doseTimes = entries,
                            startDate = med.startDate,
                            treatmentType = med.treatmentType,
                            durationValueText = med.durationValue?.toString() ?: "",
                            endDate = med.endDate,
                            endDateManuallyEdited = med.endDate != null && med.endDate != computedEnd,
                            status = med.status,
                            isLoading = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false, validationError = "Medication not found") }
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, validationError = null) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun onColorChange(hex: String) {
        _uiState.update { it.copy(colorHex = hex.uppercase()) }
    }

    fun onStatusChange(status: TreatmentStatus) {
        _uiState.update { it.copy(status = status) }
    }

    fun onImagePicked(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingImage = true) }
            val storedUri = imageStorageManager.persistImageFromUri(uri)
            _uiState.update {
                it.copy(
                    imageUri = storedUri ?: it.imageUri,
                    isProcessingImage = false
                )
            }
        }
    }

    fun clearImage() {
        _uiState.update { it.copy(imageUri = null) }
    }

    fun onDosesPerDayChange(count: Int) {
        val clamped = count.coerceIn(1, 16)
        _uiState.update { current ->
            val updated = current.doseTimes.toMutableList()
            while (updated.size < clamped) {
                // Default new slot to a plain user-editable time (copy previous or 08:00) without medical recommendation
                val fallback = updated.lastOrNull()?.time ?: LocalTime.of(8, 0)
                updated.add(DoseTimeEntry(time = fallback))
            }
            if (updated.size > clamped) {
                updated.subList(clamped, updated.size).clear()
            }
            current.copy(dosesPerDay = clamped, doseTimes = updated, validationError = null)
        }
    }

    fun onDoseTimeChange(index: Int, time: LocalTime) {
        _uiState.update { current ->
            val updated = current.doseTimes.toMutableList()
            if (index in updated.indices) {
                updated[index] = updated[index].copy(time = time)
            }
            current.copy(doseTimes = updated)
        }
    }

    fun onDoseEnabledToggle(index: Int, enabled: Boolean) {
        _uiState.update { current ->
            val updated = current.doseTimes.toMutableList()
            if (index in updated.indices) {
                updated[index] = updated[index].copy(enabled = enabled)
            }
            current.copy(doseTimes = updated)
        }
    }

    fun onStartDateChange(newStart: LocalDate) {
        _uiState.update { current ->
            val durationVal = current.durationValueText.toIntOrNull()
            val newEnd = when {
                current.treatmentType == TreatmentType.OPEN_ENDED -> null
                current.endDateManuallyEdited && current.endDate != null && !current.endDate.isBefore(newStart) ->
                    current.endDate
                else -> TreatmentCalculator.calculateEndDate(newStart, current.treatmentType, durationVal)
            }
            current.copy(startDate = newStart, endDate = newEnd, validationError = null)
        }
    }

    fun onTreatmentTypeChange(type: TreatmentType) {
        _uiState.update { current ->
            val defaultDuration = when (type) {
                TreatmentType.FIXED_DAYS -> current.durationValueText.toIntOrNull()?.takeIf { it > 0 } ?: 14
                TreatmentType.FIXED_WEEKS -> current.durationValueText.toIntOrNull()?.takeIf { it > 0 } ?: 2
                TreatmentType.FIXED_MONTHS -> current.durationValueText.toIntOrNull()?.takeIf { it > 0 } ?: 1
                TreatmentType.OPEN_ENDED -> null
            }
            val newEnd = TreatmentCalculator.calculateEndDate(
                current.startDate,
                type,
                defaultDuration
            )
            current.copy(
                treatmentType = type,
                durationValueText = defaultDuration?.toString() ?: "",
                endDate = newEnd,
                endDateManuallyEdited = false,
                validationError = null
            )
        }
    }

    fun onDurationValueChange(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(4)
        _uiState.update { current ->
            val numeric = digitsOnly.toIntOrNull()
            val newEnd = TreatmentCalculator.calculateEndDate(
                current.startDate,
                current.treatmentType,
                numeric
            )
            current.copy(
                durationValueText = digitsOnly,
                endDate = newEnd,
                endDateManuallyEdited = false,
                validationError = null
            )
        }
    }

    fun onEndDateManuallySelected(newEnd: LocalDate) {
        _uiState.update { current ->
            val normalizedEnd = if (newEnd.isBefore(current.startDate)) current.startDate else newEnd
            val inclusiveDays = TreatmentCalculator.totalDaysInclusive(current.startDate, normalizedEnd)
            current.copy(
                endDate = normalizedEnd,
                endDateManuallyEdited = true,
                treatmentType = if (current.treatmentType == TreatmentType.OPEN_ENDED) {
                    TreatmentType.FIXED_DAYS
                } else {
                    current.treatmentType
                },
                durationValueText = if (current.treatmentType == TreatmentType.OPEN_ENDED) {
                    inclusiveDays?.toString().orEmpty()
                } else {
                    current.durationValueText
                },
                validationError = null
            )
        }
    }

    fun saveMedication() {
        val current = _uiState.value
        val trimmedName = current.name.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(validationError = "Please enter a medication name.") }
            return
        }
        if (current.doseTimes.isEmpty()) {
            _uiState.update { it.copy(validationError = "Add at least one daily dose time.") }
            return
        }
        if (current.treatmentType != TreatmentType.OPEN_ENDED) {
            val durationVal = current.durationValueText.toIntOrNull()
            if (current.endDate == null && (durationVal == null || durationVal <= 0)) {
                _uiState.update { it.copy(validationError = "Enter a valid treatment duration or end date.") }
                return
            }
            if (current.endDate != null && current.endDate.isBefore(current.startDate)) {
                _uiState.update { it.copy(validationError = "End date cannot be before start date.") }
                return
            }
        }

        val durationValue = if (current.treatmentType == TreatmentType.OPEN_ENDED) {
            null
        } else {
            current.durationValueText.toIntOrNull()?.takeIf { it > 0 }
        }
        val finalEndDate = if (current.treatmentType == TreatmentType.OPEN_ENDED) {
            null
        } else {
            current.endDate ?: TreatmentCalculator.calculateEndDate(
                current.startDate,
                current.treatmentType,
                durationValue
            )
        }

        val schedules = current.doseTimes
            .sortedBy { it.time }
            .mapIndexed { idx, entry ->
                MedicationSchedule(
                    id = entry.id,
                    medicationId = current.medicationId,
                    doseIndex = idx,
                    reminderTime = entry.time,
                    enabled = entry.enabled
                )
            }

        val medication = Medication(
            id = current.medicationId,
            name = trimmedName,
            description = current.description.trim(),
            imageUri = current.imageUri,
            colorHex = current.colorHex,
            dosesPerDay = schedules.size,
            startDate = current.startDate,
            endDate = finalEndDate,
            durationValue = durationValue,
            durationUnit = TreatmentCalculator.unitForType(current.treatmentType),
            treatmentType = current.treatmentType,
            status = current.status,
            isArchived = false,
            schedules = schedules
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            medicationRepository.saveMedication(medication)
            _uiState.update { it.copy(isSaving = false, savedSuccessfully = true) }
        }
    }

    class Factory(
        private val editingMedicationId: String?,
        private val medicationRepository: MedicationRepository,
        private val settingsRepository: SettingsRepository,
        private val imageStorageManager: ImageStorageManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MedicationFormViewModel(
                editingMedicationId,
                medicationRepository,
                settingsRepository,
                imageStorageManager
            ) as T
        }
    }
}
