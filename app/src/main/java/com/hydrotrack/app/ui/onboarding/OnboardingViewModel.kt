package com.hydrotrack.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hydrotrack.app.data.repository.HydroTrackRepository
import com.hydrotrack.app.domain.usecase.CalculateDailyGoalUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val weightInput: String = "70",
    val mlPerKgFactor: Int = 32,
    val previewTargetMl: Int = 2240,
    val weightError: String? = null,
    val isSaving: Boolean = false
)

class OnboardingViewModel(
    private val repository: HydroTrackRepository,
    private val calculateDailyGoal: CalculateDailyGoalUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onWeightChanged(raw: String) {
        val cleaned = raw.replace(',', '.')
        val parsed = cleaned.toFloatOrNull()
        val factor = _uiState.value.mlPerKgFactor
        val preview = if (parsed != null && parsed > 0f) {
            calculateDailyGoal.calculateBasalMl(
                weightKg = parsed,
                mlPerKgFactor = factor,
                minFloorMl = 0
            )
        } else {
            0
        }
        val error = when {
            raw.isBlank() -> "Introduce tu peso en kg"
            parsed == null || parsed <= 0f -> "Peso no válido"
            parsed < 20f || parsed > 300f -> "Introduce un peso entre 20 y 300 kg"
            else -> null
        }
        _uiState.update {
            it.copy(
                weightInput = raw,
                previewTargetMl = preview,
                weightError = error
            )
        }
    }

    fun onFactorChanged(factor: Int) {
        val clamped = factor.coerceIn(30, 35)
        val parsedWeight = _uiState.value.weightInput.replace(',', '.').toFloatOrNull()
        val preview = if (parsedWeight != null && parsedWeight > 0f) {
            calculateDailyGoal.calculateBasalMl(
                weightKg = parsedWeight,
                mlPerKgFactor = clamped,
                minFloorMl = 0
            )
        } else {
            0
        }
        _uiState.update {
            it.copy(
                mlPerKgFactor = clamped,
                previewTargetMl = preview
            )
        }
    }

    fun saveAndStart() {
        val current = _uiState.value
        val weight = current.weightInput.replace(',', '.').toFloatOrNull()
        if (weight == null || weight < 20f || weight > 300f) {
            _uiState.update { it.copy(weightError = "Introduce un peso válido entre 20 y 300 kg") }
            return
        }
        if (current.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, weightError = null) }
            repository.completeOnboarding(
                weightKg = weight,
                mlPerKgFactor = current.mlPerKgFactor
            )
            _uiState.update { it.copy(isSaving = false) }
        }
    }

    companion object {
        fun factory(
            repository: HydroTrackRepository,
            calculateDailyGoal: CalculateDailyGoalUseCase
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return OnboardingViewModel(repository, calculateDailyGoal) as T
            }
        }
    }
}
