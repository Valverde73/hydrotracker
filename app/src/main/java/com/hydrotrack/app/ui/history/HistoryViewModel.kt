package com.hydrotrack.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hydrotrack.app.data.repository.HydroTrackRepository
import com.hydrotrack.app.domain.model.DailyHydrationRecord
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import kotlin.math.roundToInt

data class HistoryUiState(
    val selectedDays: Int = 7,
    val records: List<DailyHydrationRecord> = emptyList(),
    val averageEffectiveMl: Int = 0,
    val daysGoalMet: Int = 0,
    val streakDays: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val repository: HydroTrackRepository
) : ViewModel() {

    private val selectedDaysFlow = MutableStateFlow(7)

    val uiState: StateFlow<HistoryUiState> = combine(
        selectedDaysFlow,
        selectedDaysFlow.flatMapLatest { days ->
            repository.observeHistory(days = days, today = LocalDate.now())
        },
        repository.observeStreak(LocalDate.now())
    ) { days, records, streak ->
        val avgEffective = if (records.isEmpty()) {
            0
        } else {
            records.map { it.effectiveHydrationMl }.average().roundToInt()
        }
        val metCount = records.count { it.isGoalMet }
        HistoryUiState(
            selectedDays = days,
            records = records,
            averageEffectiveMl = avgEffective,
            daysGoalMet = metCount,
            streakDays = streak
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun selectDays(days: Int) {
        selectedDaysFlow.value = if (days == 14) 14 else 7
    }

    companion object {
        fun factory(repository: HydroTrackRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HistoryViewModel(repository) as T
                }
            }
    }
}
