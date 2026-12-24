package com.eyecare.app.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eyecare.app.domain.model.AdherenceSummary
import com.eyecare.app.domain.model.AppSettings
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.Medication
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.model.TreatmentStatus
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
    val upcomingDoses: List<MedicationDose> = emptyList(),
    val missedDoses: List<MedicationDose> = emptyList(),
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
    private var lastGeneratedDate = today

    init {
        viewModelScope.launch {
            while (true) {
                val now = LocalDateTime.now()
                ticker.value = now
                val currentDate = now.toLocalDate()
                if (currentDate != lastGeneratedDate) {
                    lastGeneratedDate = currentDate
                    medicationRepository.generateDosesForDateRange(
                        currentDate,
                        currentDate.plusDays(14)
                    )
                }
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
        medicationRepository.observeDosesInRange(today.minusDays(7), today.plusDays(14)),
        settingsRepository.settings
    ) { now, allMeds, windowDoses, settings ->
        val currentToday = now.toLocalDate()
        val activeMeds = allMeds.filter { it.status == TreatmentStatus.ACTIVE }
        val activeWindowDoses = windowDoses.filter {
            !it.medicationIsArchived && it.medicationStatus == TreatmentStatus.ACTIVE
        }
        val todayDoses = activeWindowDoses.filter { it.scheduledDateTime.toLocalDate() == currentToday }
        val missedDoses = activeWindowDoses
            .filter { it.status == DoseStatus.MISSED }
            .sortedByDescending { it.scheduledDateTime }
        val upcomingToday = todayDoses
            .filter { it.status == DoseStatus.UPCOMING }
            .sortedBy { it.scheduledDateTime }
        val upcomingDoses = if (upcomingToday.isNotEmpty()) {
            upcomingToday
        } else {
            activeWindowDoses
                .filter {
                    it.status == DoseStatus.UPCOMING &&
                        !it.scheduledDateTime.isBefore(now) &&
                        it.scheduledDateTime.toLocalDate() <= currentToday.plusDays(1)
                }
                .sortedBy { it.scheduledDateTime }
                .take(5)
        }
        val summary = AdherenceCalculator.summarize(todayDoses)
        val nextDose = AdherenceCalculator.findNextUpcomingDose(activeWindowDoses, now)
        val countdown = nextDose?.let { AdherenceCalculator.formatCountdown(now, it.scheduledDateTime) }

        DashboardUiState(
            now = now,
            today = currentToday,
            medications = allMeds,
            activeMedicationCount = activeMeds.size,
            todayDoses = todayDoses,
            upcomingDoses = upcomingDoses,
            missedDoses = missedDoses,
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
