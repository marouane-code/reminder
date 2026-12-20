package com.eyecare.app.ui.screens.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eyecare.app.domain.model.AdherenceSummary
import com.eyecare.app.domain.model.AppSettings
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.Medication
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.model.TreatmentProgress
import com.eyecare.app.domain.model.TreatmentStatus
import com.eyecare.app.domain.repository.MedicationRepository
import com.eyecare.app.domain.repository.SettingsRepository
import com.eyecare.app.domain.util.AdherenceCalculator
import com.eyecare.app.domain.util.TreatmentCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

data class MedicationDetailsUiState(
    val medication: Medication? = null,
    val doses: List<MedicationDose> = emptyList(),
    val summary: AdherenceSummary = AdherenceSummary(0, 0, 0, 0, 0, 0f),
    val resolvedAdherencePercent: Float = 0f,
    val progress: TreatmentProgress? = null,
    val settings: AppSettings = AppSettings(),
    val deleted: Boolean = false
)

class MedicationDetailsViewModel(
    private val medicationId: String,
    private val medicationRepository: MedicationRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val deletedFlag = MutableStateFlow(false)

    val uiState: StateFlow<MedicationDetailsUiState> = combine(
        medicationRepository.observeMedicationById(medicationId),
        medicationRepository.observeDosesForMedication(medicationId),
        settingsRepository.settings,
        deletedFlag
    ) { med, doses, settings, deleted ->
        val progress = med?.let {
            TreatmentCalculator.calculateProgress(it.startDate, it.endDate, LocalDate.now())
        }
        MedicationDetailsUiState(
            medication = med,
            doses = doses,
            summary = AdherenceCalculator.summarize(doses),
            resolvedAdherencePercent = AdherenceCalculator.resolvedAdherencePercent(doses),
            progress = progress,
            settings = settings,
            deleted = deleted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MedicationDetailsUiState()
    )

    fun togglePauseResume() {
        val current = uiState.value.medication ?: return
        val newStatus = if (current.status == TreatmentStatus.PAUSED) {
            TreatmentStatus.ACTIVE
        } else {
            TreatmentStatus.PAUSED
        }
        viewModelScope.launch {
            medicationRepository.updateMedicationStatus(current.id, newStatus)
        }
    }

    fun markCompleted() {
        val current = uiState.value.medication ?: return
        viewModelScope.launch {
            medicationRepository.updateMedicationStatus(current.id, TreatmentStatus.COMPLETED)
        }
    }

    fun reactivate() {
        val current = uiState.value.medication ?: return
        viewModelScope.launch {
            medicationRepository.updateMedicationStatus(current.id, TreatmentStatus.ACTIVE)
        }
    }

    fun deleteMedication(keepHistory: Boolean) {
        viewModelScope.launch {
            medicationRepository.deleteMedication(medicationId, keepHistory = keepHistory)
            deletedFlag.value = true
        }
    }

    fun markDoseTaken(doseId: String) {
        viewModelScope.launch {
            medicationRepository.updateDoseStatus(doseId, DoseStatus.TAKEN, LocalDateTime.now())
        }
    }

    fun undoDose(doseId: String) {
        viewModelScope.launch {
            medicationRepository.undoDoseStatus(doseId)
        }
    }

    class Factory(
        private val medicationId: String,
        private val medicationRepository: MedicationRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MedicationDetailsViewModel(medicationId, medicationRepository, settingsRepository) as T
        }
    }
}
