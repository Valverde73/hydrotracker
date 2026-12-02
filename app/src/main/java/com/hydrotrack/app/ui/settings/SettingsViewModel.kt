package com.hydrotrack.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hydrotrack.app.data.repository.HydroTrackRepository
import com.hydrotrack.app.domain.usecase.CalculateDailyGoalUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class SettingsUiState(
    val isLoaded: Boolean = false,
    val weightInput: String = "70",
    val factorInput: String = "32",
    val minFloorInput: String = "0",
    val trainingBonusInput: String = "500",
    val heatBonusInput: String = "350",
    val previewBasalMl: Int = 2240,
    val notificationsEnabled: Boolean = false,
    val notificationStartTime: String = "08:30",
    val notificationEndTime: String = "22:00",
    val notificationIntervalMinutes: Int = 90,
    val validationError: String? = null,
    val isSaving: Boolean = false
)

class SettingsViewModel(
    private val repository: HydroTrackRepository,
    private val calculateDailyGoal: CalculateDailyGoalUseCase,
    private val onSyncReminderSchedule: (Boolean) -> Unit,
    private val onSendTestNotification: (effectiveMl: Int, targetMl: Int) -> Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            val prefs = repository.userPreferencesFlow.first()
            val formattedWeight = if (prefs.weightKg % 1f == 0f) {
                prefs.weightKg.toInt().toString()
            } else {
                prefs.weightKg.toString()
            }
            val basal = calculateDailyGoal.calculateBasalMl(
                weightKg = prefs.weightKg,
                mlPerKgFactor = prefs.mlPerKgFactor,
                minFloorMl = prefs.minFloorMl
            )
            _uiState.update {
                it.copy(
                    isLoaded = true,
                    weightInput = formattedWeight,
                    factorInput = prefs.mlPerKgFactor.toString(),
                    minFloorInput = prefs.minFloorMl.toString(),
                    trainingBonusInput = prefs.trainingBonusMl.toString(),
                    heatBonusInput = prefs.heatBonusMl.toString(),
                    previewBasalMl = basal,
                    notificationsEnabled = prefs.notificationsEnabled,
                    notificationStartTime = prefs.notificationStartTime,
                    notificationEndTime = prefs.notificationEndTime,
                    notificationIntervalMinutes = prefs.notificationIntervalMinutes
                )
            }
        }
    }

    fun onWeightChanged(value: String) {
        updateFieldAndPreview { it.copy(weightInput = value) }
    }

    fun onFactorChanged(value: String) {
        if (value.all { it.isDigit() } && value.length <= 2) {
            updateFieldAndPreview { it.copy(factorInput = value) }
        }
    }

    fun onMinFloorChanged(value: String) {
        if (value.all { it.isDigit() } && value.length <= 4) {
            updateFieldAndPreview { it.copy(minFloorInput = value) }
        }
    }

    fun onTrainingBonusChanged(value: String) {
        if (value.all { it.isDigit() } && value.length <= 4) {
            updateFieldAndPreview { it.copy(trainingBonusInput = value) }
        }
    }

    fun onHeatBonusChanged(value: String) {
        if (value.all { it.isDigit() } && value.length <= 4) {
            updateFieldAndPreview { it.copy(heatBonusInput = value) }
        }
    }

    fun onNotificationsEnabledChanged(enabled: Boolean) {
        _uiState.update { it.copy(notificationsEnabled = enabled) }
        persistNotifications(syncSchedule = true)
        viewModelScope.launch {
            _messages.emit(
                if (enabled) "Recordatorios inteligentes activados"
                else "Recordatorios desactivados"
            )
        }
    }

    fun onNotificationStartTimeSelected(hour: Int, minute: Int) {
        val formatted = formatTime(hour, minute)
        _uiState.update { it.copy(notificationStartTime = formatted) }
        persistNotifications(syncSchedule = _uiState.value.notificationsEnabled)
    }

    fun onNotificationEndTimeSelected(hour: Int, minute: Int) {
        val formatted = formatTime(hour, minute)
        _uiState.update { it.copy(notificationEndTime = formatted) }
        persistNotifications(syncSchedule = _uiState.value.notificationsEnabled)
    }

    fun onNotificationIntervalChanged(minutes: Int) {
        _uiState.update { it.copy(notificationIntervalMinutes = minutes) }
        persistNotifications(syncSchedule = _uiState.value.notificationsEnabled)
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val snapshot = repository.getTodayWidgetSnapshot(LocalDate.now())
            val sent = onSendTestNotification(snapshot.effectiveHydrationMl, snapshot.targetMl)
            _messages.emit(
                if (sent) {
                    "Notificación de prueba enviada"
                } else {
                    "Activa el permiso de notificaciones en Ajustes del sistema"
                }
            )
        }
    }

    fun showNotificationPermissionDeniedMessage() {
        viewModelScope.launch {
            _messages.emit("Permiso de notificaciones denegado. No se activaron los avisos.")
        }
    }

    private fun formatTime(hour: Int, minute: Int): String {
        return String.format(java.util.Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }

    private fun persistNotifications(syncSchedule: Boolean) {
        val current = _uiState.value
        viewModelScope.launch {
            repository.updateNotificationSettings(
                enabled = current.notificationsEnabled,
                startTime = current.notificationStartTime.trim().ifBlank { "08:30" },
                endTime = current.notificationEndTime.trim().ifBlank { "22:00" },
                intervalMinutes = current.notificationIntervalMinutes.coerceIn(60, 120)
            )
            if (syncSchedule || !current.notificationsEnabled) {
                onSyncReminderSchedule(current.notificationsEnabled)
            }
        }
    }

    private fun updateFieldAndPreview(transform: (SettingsUiState) -> SettingsUiState) {
        _uiState.update { old ->
            val updated = transform(old)
            val weight = updated.weightInput.replace(',', '.').toFloatOrNull()
            val factor = updated.factorInput.toIntOrNull()
            val floor = updated.minFloorInput.toIntOrNull()
            val training = updated.trainingBonusInput.toIntOrNull()
            val heat = updated.heatBonusInput.toIntOrNull()

            val error = when {
                weight == null || weight < 20f || weight > 300f -> "Peso válido: 20–300 kg"
                factor == null || factor < 20 || factor > 60 -> "Factor válido: 20–60 ml/kg"
                floor == null || floor < 0 -> "Suelo mínimo inválido"
                training == null || training < 0 -> "Extra entreno inválido"
                heat == null || heat < 0 -> "Extra calor inválido"
                else -> null
            }

            val preview = if (weight != null && factor != null && floor != null) {
                calculateDailyGoal.calculateBasalMl(weight, factor, floor)
            } else {
                old.previewBasalMl
            }

            updated.copy(
                previewBasalMl = preview,
                validationError = error
            )
        }
    }

    fun saveProfileSettings() {
        val current = _uiState.value
        val weight = current.weightInput.replace(',', '.').toFloatOrNull()
        val factor = current.factorInput.toIntOrNull()
        val floor = current.minFloorInput.toIntOrNull()
        val training = current.trainingBonusInput.toIntOrNull()
        val heat = current.heatBonusInput.toIntOrNull()

        if (weight == null || weight < 20f || weight > 300f ||
            factor == null || factor < 20 || factor > 60 ||
            floor == null || floor < 0 ||
            training == null || training < 0 ||
            heat == null || heat < 0
        ) {
            _uiState.update { it.copy(validationError = "Revisa los valores numéricos") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, validationError = null) }
            repository.updateProfileAndRecalculateToday(
                weightKg = weight,
                mlPerKgFactor = factor,
                minFloorMl = floor,
                trainingBonusMl = training,
                heatBonusMl = heat,
                today = LocalDate.now()
            )
            _uiState.update { it.copy(isSaving = false) }
            _messages.emit("Ajustes guardados y objetivo de hoy recalculado")
        }
    }

    companion object {
        fun factory(
            repository: HydroTrackRepository,
            calculateDailyGoal: CalculateDailyGoalUseCase,
            onSyncReminderSchedule: (Boolean) -> Unit,
            onSendTestNotification: (effectiveMl: Int, targetMl: Int) -> Boolean
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(
                    repository = repository,
                    calculateDailyGoal = calculateDailyGoal,
                    onSyncReminderSchedule = onSyncReminderSchedule,
                    onSendTestNotification = onSendTestNotification
                ) as T
            }
        }
    }
}
