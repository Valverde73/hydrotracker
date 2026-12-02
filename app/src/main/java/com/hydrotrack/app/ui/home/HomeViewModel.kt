package com.hydrotrack.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hydrotrack.app.data.local.entity.IntakeLogEntity
import com.hydrotrack.app.data.repository.HydroTrackRepository
import com.hydrotrack.app.domain.model.DrinkComponent
import com.hydrotrack.app.domain.model.DrinkPreset
import com.hydrotrack.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeUiState(
    val isLoading: Boolean = true,
    val targetMl: Int = 2240,
    val effectiveHydrationMl: Int = 0,
    val totalVolumeMl: Int = 0,
    val isTrainingDay: Boolean = false,
    val isHotWeather: Boolean = false,
    val trainingBonusMl: Int = 500,
    val heatBonusMl: Int = 350,
    val streakDays: Int = 0,
    val isTodayGoalMet: Boolean = false,
    val presets: List<DrinkPreset> = emptyList(),
    val todayLogs: List<IntakeLogEntity> = emptyList()
)

sealed interface HomeEvent {
    data class ShowUndoLogAdded(val logId: Long, val drinkName: String, val effectiveMl: Int) : HomeEvent
    data class ShowUndoLogDeleted(val deletedLog: IntakeLogEntity) : HomeEvent
    data class ShowMessage(val message: String) : HomeEvent
}

class HomeViewModel(
    private val repository: HydroTrackRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<HomeEvent>()
    val events: SharedFlow<HomeEvent> = _events.asSharedFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeGoalForDate(),
        repository.observeIntakesForDate(),
        repository.observePresets(),
        repository.observeStreak(),
        repository.userPreferencesFlow
    ) { goal, logs, presets, streak, prefs: UserPreferences ->
        val effectiveSum = logs.sumOf { it.effectiveHydrationMl }
        val totalSum = logs.sumOf { it.totalVolumeMl }
        val target = goal?.targetMl ?: (prefs.weightKg * prefs.mlPerKgFactor).toInt()
            .coerceAtLeast(prefs.minFloorMl)
        HomeUiState(
            isLoading = false,
            targetMl = target,
            effectiveHydrationMl = effectiveSum,
            totalVolumeMl = totalSum,
            isTrainingDay = goal?.isTrainingDay ?: false,
            isHotWeather = goal?.isHotWeather ?: false,
            trainingBonusMl = prefs.trainingBonusMl,
            heatBonusMl = prefs.heatBonusMl,
            streakDays = streak,
            isTodayGoalMet = target > 0 && effectiveSum >= target,
            presets = presets,
            todayLogs = logs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitializedForToday(LocalDate.now())
        }
    }

    fun toggleTrainingDay() {
        viewModelScope.launch {
            repository.toggleTrainingDay(LocalDate.now())
        }
    }

    fun toggleHotWeather() {
        viewModelScope.launch {
            repository.toggleHotWeather(LocalDate.now())
        }
    }

    fun logPreset(preset: DrinkPreset) {
        viewModelScope.launch {
            val insertedId = repository.logPresetIntake(preset, LocalDate.now())
            _events.emit(
                HomeEvent.ShowUndoLogAdded(
                    logId = insertedId,
                    drinkName = preset.name,
                    effectiveMl = preset.effectiveHydrationMl
                )
            )
        }
    }

    fun undoLogAdded(logId: Long) {
        viewModelScope.launch {
            repository.deleteIntakeLog(logId)
        }
    }

    fun deleteLog(log: IntakeLogEntity) {
        viewModelScope.launch {
            repository.deleteIntakeLog(log.id)
            _events.emit(HomeEvent.ShowUndoLogDeleted(log))
        }
    }

    fun undoLogDeleted(log: IntakeLogEntity) {
        viewModelScope.launch {
            repository.restoreIntakeLog(log)
        }
    }

    fun savePreset(
        id: Long?,
        name: String,
        iconName: String,
        components: List<DrinkComponent>
    ) {
        viewModelScope.launch {
            repository.savePreset(id, name, iconName, components)
            _events.emit(
                HomeEvent.ShowMessage(
                    if (id == null) "Bebida guardada" else "Bebida actualizada"
                )
            )
        }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch {
            repository.deletePreset(id)
            _events.emit(HomeEvent.ShowMessage("Bebida eliminada"))
        }
    }

    companion object {
        fun factory(repository: HydroTrackRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(repository) as T
                }
            }
    }
}
