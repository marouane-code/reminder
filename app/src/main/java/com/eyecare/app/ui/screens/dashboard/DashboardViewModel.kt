package com.eyecare.app.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eyecare.app.domain.model.AdherenceSummary
import com.eyecare.app.domain.model.AppSettings
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.Medication
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.repository.MedicationRepository
import com.eyecare.app.domain.repository.SettingsRepository
import com.eyecare.app.domain.util.AdherenceCalculator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

data class DashboardUiState(
    val now: LocalDateTime = LocalDateTime.now(),
    val today: LocalDate = LocalDate.now(),
    val medications: List<Medication> = emptyList(),
    val activeMedicationCount: Int = 0,
    val todayDoses: List<MedicationDose> = emptyList(),
    val summary: AdherenceSummary = AdherenceSummary(0, 0, 0, 0, 0, 0f),
    val nextDose: MedicationDose? = null,
    val nextCountdown: String? = null,
    val settings: AppSettings = AppSettings()
)

class DashboardViewModel(
    private val medicationRepository: MedicationRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val ticker = MutableStateFlow(LocalDateTime.now())
    private val today = LocalDate.now()

    init {
        viewModelScope.launch {
            while (true) {
                ticker.value = LocalDateTime.now()
                delay(1000L)
            }
        }
        viewModelScope.launch {
            medicationRepository.generateDosesForDateRange(today, today.plusDays(14))
        }
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        ticker,
        medicationRepository.observeAllMedications(includeArchived = false),
        medicationRepository.observeDosesForDate(today),
        medicationRepository.observeDosesInRange(today, today.plusDays(14)),
        settingsRepository.settings
    ) { now, allMeds, todayDoses, upcomingWindow, settings ->
        val activeMeds = allMeds.filter { it.status == com.eyecare.app.domain.model.TreatmentStatus.ACTIVE }
        val summary = AdherenceCalculator.summarize(todayDoses)
        val nextDose = AdherenceCalculator.findNextUpcomingDose(upcomingWindow, now)
        val countdown = nextDose?.let { AdherenceCalculator.formatCountdown(now, it.scheduledDateTime) }

        DashboardUiState(
            now = now,
            today = now.toLocalDate(),
            medications = allMeds,
            activeMedicationCount = activeMeds.size,
            todayDoses = todayDoses,
            summary = summary,
            nextDose = nextDose,
            nextCountdown = countdown,
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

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
            return DashboardViewModel(medicationRepository, settingsRepository) as T
        }
    }
}
