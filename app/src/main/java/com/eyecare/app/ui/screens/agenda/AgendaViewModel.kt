package com.eyecare.app.ui.screens.agenda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eyecare.app.domain.model.AdherenceSummary
import com.eyecare.app.domain.model.AppSettings
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.repository.MedicationRepository
import com.eyecare.app.domain.repository.SettingsRepository
import com.eyecare.app.domain.util.AdherenceCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

data class AgendaUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val doses: List<MedicationDose> = emptyList(),
    val summary: AdherenceSummary = AdherenceSummary(0, 0, 0, 0, 0, 0f),
    val settings: AppSettings = AppSettings()
)

@OptIn(ExperimentalCoroutinesApi::class)
class AgendaViewModel(
    private val medicationRepository: MedicationRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())

    init {
        viewModelScope.launch {
            selectedDate.collect { date ->
                medicationRepository.generateDosesForDateRange(date, date)
            }
        }
    }

    val uiState: StateFlow<AgendaUiState> = combine(
        selectedDate,
        selectedDate.flatMapLatest { date -> medicationRepository.observeDosesForDate(date) },
        settingsRepository.settings
    ) { date, doses, settings ->
        AgendaUiState(
            selectedDate = date,
            doses = doses,
            summary = AdherenceCalculator.summarize(doses),
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AgendaUiState()
    )

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun previousDay() {
        selectedDate.value = selectedDate.value.minusDays(1)
    }

    fun nextDay() {
        selectedDate.value = selectedDate.value.plusDays(1)
    }

    fun goToToday() {
        selectedDate.value = LocalDate.now()
    }

    fun markDoseTaken(doseId: String) {
        viewModelScope.launch {
            medicationRepository.updateDoseStatus(doseId, DoseStatus.TAKEN, LocalDateTime.now())
        }
    }

    fun skipDose(doseId: String) {
        viewModelScope.launch {
            medicationRepository.updateDoseStatus(doseId, DoseStatus.SKIPPED, null)
        }
    }

    fun undoDose(doseId: String) {
        viewModelScope.launch {
            medicationRepository.undoDoseStatus(doseId)
        }
    }

    class Factory(
        private val medicationRepository: MedicationRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AgendaViewModel(medicationRepository, settingsRepository) as T
        }
    }
}
