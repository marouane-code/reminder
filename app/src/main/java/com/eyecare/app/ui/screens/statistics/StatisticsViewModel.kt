package com.eyecare.app.ui.screens.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eyecare.app.domain.model.AdherenceSummary
import com.eyecare.app.domain.model.DailyAdherencePoint
import com.eyecare.app.domain.model.MedicationAdherenceStats
import com.eyecare.app.domain.repository.MedicationRepository
import com.eyecare.app.domain.util.AdherenceCalculator
import com.eyecare.app.domain.util.TreatmentCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

enum class StatsRange(val label: String, val days: Long) {
    WEEK("7 Days", 7),
    MONTH("30 Days", 30)
}

data class StatisticsUiState(
    val selectedRange: StatsRange = StatsRange.WEEK,
    val summary: AdherenceSummary = AdherenceSummary(0, 0, 0, 0, 0, 0f),
    val resolvedAdherencePercent: Float = 0f,
    val dailyPoints: List<DailyAdherencePoint> = emptyList(),
    val medicationStats: List<MedicationAdherenceStats> = emptyList()
)

class StatisticsViewModel(
    medicationRepository: MedicationRepository
) : ViewModel() {

    private val selectedRange = MutableStateFlow(StatsRange.WEEK)

    val uiState: StateFlow<StatisticsUiState> = combine(
        selectedRange,
        medicationRepository.observeAllMedications(includeArchived = true),
        medicationRepository.observeAllDoses()
    ) { range, meds, allDoses ->
        val today = LocalDate.now()
        val startDate = today.minusDays(range.days - 1)
        val rangeDoses = allDoses.filter {
            val d = it.scheduledDateTime.toLocalDate()
            !d.isBefore(startDate) && !d.isAfter(today)
        }
        val summary = AdherenceCalculator.summarize(rangeDoses)
        val resolvedPercent = AdherenceCalculator.resolvedAdherencePercent(rangeDoses)
        val points = AdherenceCalculator.groupByDate(rangeDoses, startDate, today)

        val medStats = meds.mapNotNull { med ->
            val medDoses = rangeDoses.filter { it.medicationId == med.id }
            if (med.isArchived && medDoses.isEmpty()) return@mapNotNull null
            MedicationAdherenceStats(
                medication = med,
                summary = AdherenceCalculator.summarize(medDoses),
                progress = TreatmentCalculator.calculateProgress(med.startDate, med.endDate, today)
            )
        }

        StatisticsUiState(
            selectedRange = range,
            summary = summary,
            resolvedAdherencePercent = resolvedPercent,
            dailyPoints = points,
            medicationStats = medStats
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatisticsUiState()
    )

    fun selectRange(range: StatsRange) {
        selectedRange.value = range
    }

    class Factory(
        private val medicationRepository: MedicationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatisticsViewModel(medicationRepository) as T
        }
    }
}
