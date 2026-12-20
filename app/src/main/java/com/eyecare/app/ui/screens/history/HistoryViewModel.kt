package com.eyecare.app.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eyecare.app.domain.model.AppSettings
import com.eyecare.app.domain.model.DoseStatus
import com.eyecare.app.domain.model.MedicationDose
import com.eyecare.app.domain.repository.MedicationRepository
import com.eyecare.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HistoryUiState(
    val searchQuery: String = "",
    val selectedStatus: DoseStatus? = null,
    val groupedDoses: Map<LocalDate, List<MedicationDose>> = emptyMap(),
    val totalRecords: Int = 0,
    val settings: AppSettings = AppSettings()
)

class HistoryViewModel(
    private val medicationRepository: MedicationRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedStatus = MutableStateFlow<DoseStatus?>(null)

    val uiState: StateFlow<HistoryUiState> = combine(
        searchQuery,
        selectedStatus,
        medicationRepository.observeAllDoses(),
        settingsRepository.settings
    ) { query, statusFilter, doses, settings ->
        val filtered = doses.filter { dose ->
            val matchesQuery = query.isBlank() ||
                dose.medicationName.contains(query.trim(), ignoreCase = true)
            val matchesStatus = statusFilter == null || dose.status == statusFilter
            matchesQuery && matchesStatus
        }
        HistoryUiState(
            searchQuery = query,
            selectedStatus = statusFilter,
            groupedDoses = filtered.groupBy { it.scheduledDateTime.toLocalDate() },
            totalRecords = filtered.size,
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onStatusFilterChange(status: DoseStatus?) {
        selectedStatus.value = status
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
            return HistoryViewModel(medicationRepository, settingsRepository) as T
        }
    }
}
