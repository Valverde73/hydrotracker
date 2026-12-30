package com.hydrotrack.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hydrotrack.app.data.repository.HydroTrackRepository
import com.hydrotrack.app.domain.model.DrinkPreset
import com.hydrotrack.app.widget.WidgetPresetMapper
import com.hydrotrack.app.widget.WidgetPresetSlot
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class WidgetCustomizationUiState(
    val isLoading: Boolean = true,
    val availablePresets: List<DrinkPreset> = emptyList(),
    val selectedSlotIds: List<Long?> = List(WidgetPresetMapper.DEFAULT_SLOT_COUNT) { null },
    val previewEffectiveMl: Int = 0,
    val previewTargetMl: Int = 2000,
    val isSaving: Boolean = false,
    val hasUnsavedChanges: Boolean = false
) {
    val slotPresets: List<DrinkPreset?>
        get() {
            val resolved = WidgetPresetMapper.resolveSlotPresets(
                availablePresets = availablePresets,
                configuredPresetIds = selectedSlotIds,
                maxSlots = WidgetPresetMapper.DEFAULT_SLOT_COUNT
            )
            return List(WidgetPresetMapper.DEFAULT_SLOT_COUNT) { index ->
                resolved.getOrNull(index)
            }
        }

    val resolvedPreviewSlots: List<WidgetPresetSlot>
        get() = WidgetPresetMapper.mapToSlots(
            presets = availablePresets,
            configuredPresetIds = selectedSlotIds,
            maxSlots = WidgetPresetMapper.DEFAULT_SLOT_COUNT
        )
}

class WidgetCustomizationViewModel(
    private val repository: HydroTrackRepository,
    private val onForceWidgetRefresh: suspend () -> Unit
) : ViewModel() {

    private val _uiState = MutableStateFlow(WidgetCustomizationUiState())
    val uiState: StateFlow<WidgetCustomizationUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitializedForToday(LocalDate.now())
            val snapshot = repository.getTodayWidgetSnapshot(LocalDate.now())
            _uiState.update {
                it.copy(
                    previewEffectiveMl = snapshot.effectiveHydrationMl,
                    previewTargetMl = snapshot.targetMl.coerceAtLeast(1)
                )
            }
        }

        viewModelScope.launch {
            combine(
                repository.observePresets(),
                repository.userPreferencesFlow
            ) { presets, prefs ->
                presets to prefs.widgetPresetIds
            }.collect { (presets, configuredIds) ->
                _uiState.update { current ->
                    val baseIds = if (current.hasUnsavedChanges) {
                        current.selectedSlotIds
                    } else {
                        configuredIds
                    }
                    val resolved = WidgetPresetMapper.resolveSlotPresets(
                        availablePresets = presets,
                        configuredPresetIds = baseIds,
                        maxSlots = WidgetPresetMapper.DEFAULT_SLOT_COUNT
                    )
                    val paddedIds = List(WidgetPresetMapper.DEFAULT_SLOT_COUNT) { index ->
                        resolved.getOrNull(index)?.id
                    }
                    current.copy(
                        isLoading = false,
                        availablePresets = presets,
                        selectedSlotIds = paddedIds
                    )
                }
            }
        }
    }

    fun onSlotPresetSelected(slotIndex: Int, presetId: Long) {
        if (slotIndex !in 0 until WidgetPresetMapper.DEFAULT_SLOT_COUNT) return
        _uiState.update { current ->
            val updated = current.selectedSlotIds.toMutableList()
            while (updated.size < WidgetPresetMapper.DEFAULT_SLOT_COUNT) {
                updated.add(null)
            }
            updated[slotIndex] = presetId
            current.copy(
                selectedSlotIds = updated,
                hasUnsavedChanges = true
            )
        }
    }

    fun resetToDefaultOrder() {
        _uiState.update { current ->
            val defaultIds = List(WidgetPresetMapper.DEFAULT_SLOT_COUNT) { index ->
                current.availablePresets.getOrNull(index)?.id
            }
            current.copy(
                selectedSlotIds = defaultIds,
                hasUnsavedChanges = true
            )
        }
    }

    fun saveAndRefreshWidget() {
        val current = _uiState.value
        if (current.isSaving || current.availablePresets.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                repository.updateWidgetPresetIds(current.selectedSlotIds)
                onForceWidgetRefresh()
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        hasUnsavedChanges = false
                    )
                }
                _messages.emit("Widget panorámico actualizado")
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                _messages.emit("No se pudo actualizar el widget. Inténtalo de nuevo.")
            }
        }
    }

    companion object {
        fun factory(
            repository: HydroTrackRepository,
            onForceWidgetRefresh: suspend () -> Unit
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return WidgetCustomizationViewModel(
                    repository = repository,
                    onForceWidgetRefresh = onForceWidgetRefresh
                ) as T
            }
        }
    }
}
