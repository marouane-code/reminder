package com.eyecare.app.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eyecare.app.domain.model.AppSettings
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.repository.MedicationRepository
import com.eyecare.app.domain.repository.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

enum class CalendarViewMode(val label: String) {
    WEEK("Weekly"),
    MONTH("Monthly")
}

data class CalendarUiState(
    val viewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val displayedMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val dosesByDate: Map<LocalDate, List<MedicationDose>> = emptyMap(),
    val selectedDayDoses: List<MedicationDose> = emptyList(),
    val settings: AppSettings = AppSettings()
)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val medicationRepository: MedicationRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val viewMode = MutableStateFlow(CalendarViewMode.MONTH)
    private val displayedMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())

    init {
        viewModelScope.launch {
            displayedMonth.collect { month ->
                val rangeStart = month.atDay(1).minusDays(7)
                val rangeEnd = month.atEndOfMonth().plusDays(7)
                medicationRepository.generateDosesForDateRange(
                    maxOf(rangeStart, LocalDate.now()),
                    rangeEnd
                )
            }
        }
    }

    private val monthDosesFlow = displayedMonth.flatMapLatest { month ->
        val start = month.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val end = month.atEndOfMonth().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        medicationRepository.observeDosesInRange(start, end)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        viewMode,
        displayedMonth,
        selectedDate,
        monthDosesFlow,
        settingsRepository.settings
    ) { mode, month, selected, doses, settings ->
        val grouped = doses.groupBy { it.scheduledDateTime.toLocalDate() }
        CalendarUiState(
            viewMode = mode,
            displayedMonth = month,
            selectedDate = selected,
            dosesByDate = grouped,
            selectedDayDoses = grouped[selected].orEmpty().sortedBy { it.scheduledDateTime },
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarUiState()
    )

    fun setViewMode(mode: CalendarViewMode) {
        viewMode.value = mode
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        val targetMonth = YearMonth.from(date)
        if (targetMonth != displayedMonth.value) {
            displayedMonth.value = targetMonth
        }
    }

    fun previousPeriod() {
        if (viewMode.value == CalendarViewMode.MONTH) {
            displayedMonth.value = displayedMonth.value.minusMonths(1)
        } else {
            selectDate(selectedDate.value.minusWeeks(1))
        }
    }

    fun nextPeriod() {
        if (viewMode.value == CalendarViewMode.MONTH) {
            displayedMonth.value = displayedMonth.value.plusMonths(1)
        } else {
            selectDate(selectedDate.value.plusWeeks(1))
        }
    }

    fun goToToday() {
        val today = LocalDate.now()
        selectedDate.value = today
        displayedMonth.value = YearMonth.from(today)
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
            return CalendarViewModel(medicationRepository, settingsRepository) as T
        }
    }
}
