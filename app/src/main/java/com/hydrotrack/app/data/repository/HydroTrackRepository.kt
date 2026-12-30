package com.hydrotrack.app.data.repository

import com.hydrotrack.app.data.datastore.UserPreferencesDataStore
import com.hydrotrack.app.data.local.HydroTrackConverters
import com.hydrotrack.app.data.local.dao.DailyGoalDao
import com.hydrotrack.app.data.local.dao.DrinkPresetDao
import com.hydrotrack.app.data.local.dao.IntakeLogDao
import com.hydrotrack.app.data.local.entity.DailyGoalEntity
import com.hydrotrack.app.data.local.entity.DrinkPresetEntity
import com.hydrotrack.app.data.local.entity.IntakeLogEntity
import com.hydrotrack.app.domain.model.BeverageCategory
import com.hydrotrack.app.domain.model.DailyHydrationRecord
import com.hydrotrack.app.domain.model.DrinkComponent
import com.hydrotrack.app.domain.model.DrinkPreset
import com.hydrotrack.app.domain.model.UserPreferences
import com.hydrotrack.app.domain.model.WidgetHydrationSnapshot
import com.hydrotrack.app.domain.usecase.CalculateDailyGoalUseCase
import com.hydrotrack.app.domain.usecase.CalculateHydrationUseCase
import com.hydrotrack.app.domain.usecase.CalculateStreakUseCase
import com.hydrotrack.app.widget.WidgetPresetMapper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

class HydroTrackRepository(
    private val preferencesDataStore: UserPreferencesDataStore,
    private val dailyGoalDao: DailyGoalDao,
    private val intakeLogDao: IntakeLogDao,
    private val drinkPresetDao: DrinkPresetDao,
    private val calculateDailyGoal: CalculateDailyGoalUseCase,
    private val calculateHydration: CalculateHydrationUseCase,
    private val calculateStreak: CalculateStreakUseCase,
    private val converters: HydroTrackConverters = HydroTrackConverters(),
    private val onHydrationDataChanged: suspend () -> Unit = {}
) {
    private val initMutex = Mutex()

    val userPreferencesFlow: Flow<UserPreferences> = preferencesDataStore.userPreferencesFlow

    suspend fun ensureInitializedForToday(today: LocalDate = LocalDate.now()) {
        initMutex.withLock {
            if (!preferencesDataStore.isPresetsSeeded() && drinkPresetDao.getCount() == 0) {
                drinkPresetDao.insertAll(defaultPresetEntities())
                preferencesDataStore.markPresetsSeeded()
            } else if (!preferencesDataStore.isPresetsSeeded()) {
                preferencesDataStore.markPresetsSeeded()
            }

            val dateKey = today.toString()
            if (dailyGoalDao.getByDate(dateKey) == null) {
                val prefs = preferencesDataStore.getSnapshot()
                val targetMl = calculateDailyGoal(
                    preferences = prefs,
                    isTrainingDay = false,
                    isHotWeather = false
                )
                dailyGoalDao.upsert(
                    DailyGoalEntity(
                        date = dateKey,
                        targetMl = targetMl,
                        isTrainingDay = false,
                        isHotWeather = false
                    )
                )
            }
        }
    }

    suspend fun completeOnboarding(
        weightKg: Float,
        mlPerKgFactor: Int,
        today: LocalDate = LocalDate.now()
    ) {
        preferencesDataStore.completeOnboarding(
            weightKg = weightKg,
            mlPerKgFactor = mlPerKgFactor
        )
        val prefs = preferencesDataStore.getSnapshot()
        val dateKey = today.toString()
        val existingToday = dailyGoalDao.getByDate(dateKey)
        val isTraining = existingToday?.isTrainingDay ?: false
        val isHot = existingToday?.isHotWeather ?: false
        val targetMl = calculateDailyGoal(
            preferences = prefs,
            isTrainingDay = isTraining,
            isHotWeather = isHot
        )
        dailyGoalDao.upsert(
            DailyGoalEntity(
                date = dateKey,
                targetMl = targetMl,
                isTrainingDay = isTraining,
                isHotWeather = isHot
            )
        )
        ensureInitializedForToday(today)
        onHydrationDataChanged()
    }

    fun observeGoalForDate(date: LocalDate = LocalDate.now()): Flow<DailyGoalEntity?> {
        return dailyGoalDao.observeByDate(date.toString())
    }

    fun observeIntakesForDate(date: LocalDate = LocalDate.now()): Flow<List<IntakeLogEntity>> {
        return intakeLogDao.observeByDate(date.toString())
    }

    fun observePresets(): Flow<List<DrinkPreset>> {
        return drinkPresetDao.observeAll().map { entities ->
            entities.map { entity ->
                val components = converters.toDrinkComponents(entity.componentsJson)
                val totals = calculateHydration(components)
                DrinkPreset(
                    id = entity.id,
                    name = entity.name,
                    iconName = entity.iconName,
                    components = components,
                    totalVolumeMl = totals.totalVolumeMl,
                    effectiveHydrationMl = totals.effectiveHydrationMl
                )
            }
        }
    }

    fun observeStreak(today: LocalDate = LocalDate.now()): Flow<Int> {
        return combine(
            dailyGoalDao.observeAll(),
            intakeLogDao.observeAllDailyTotals()
        ) { goals, summaries ->
            val goalsByDate = goals.associate { LocalDate.parse(it.date) to it.targetMl }
            val effectiveByDate = summaries.associate {
                LocalDate.parse(it.date) to it.effectiveHydrationMl
            }
            calculateStreak(
                today = today,
                goalsByDate = goalsByDate,
                effectiveByDate = effectiveByDate
            )
        }
    }

    fun observeHistory(
        days: Int,
        today: LocalDate = LocalDate.now()
    ): Flow<List<DailyHydrationRecord>> {
        val safeDays = days.coerceAtLeast(1)
        val startDate = today.minusDays((safeDays - 1).toLong())
        val startDateKey = startDate.toString()
        return combine(
            dailyGoalDao.observeFromDate(startDateKey),
            intakeLogDao.observeDailyTotalsFrom(startDateKey),
            userPreferencesFlow
        ) { goals, summaries, prefs ->
            val goalsMap = goals.associateBy { it.date }
            val totalsMap = summaries.associateBy { it.date }
            val fallbackBasalTarget = calculateDailyGoal(
                preferences = prefs,
                isTrainingDay = false,
                isHotWeather = false
            )
            (0 until safeDays).map { offset ->
                val date = startDate.plusDays(offset.toLong())
                val key = date.toString()
                val goal = goalsMap[key]
                val summary = totalsMap[key]
                DailyHydrationRecord(
                    date = date,
                    targetMl = goal?.targetMl ?: fallbackBasalTarget,
                    effectiveHydrationMl = summary?.effectiveHydrationMl ?: 0,
                    totalVolumeMl = summary?.totalVolumeMl ?: 0,
                    isTrainingDay = goal?.isTrainingDay ?: false,
                    isHotWeather = goal?.isHotWeather ?: false
                )
            }
        }
    }

    suspend fun toggleTrainingDay(today: LocalDate = LocalDate.now()) {
        updateTodayModifiers(today) { current ->
            current.copy(isTrainingDay = !current.isTrainingDay)
        }
    }

    suspend fun toggleHotWeather(today: LocalDate = LocalDate.now()) {
        updateTodayModifiers(today) { current ->
            current.copy(isHotWeather = !current.isHotWeather)
        }
    }

    private suspend fun updateTodayModifiers(
        today: LocalDate,
        transform: (DailyGoalEntity) -> DailyGoalEntity
    ) {
        val prefs = preferencesDataStore.getSnapshot()
        val dateKey = today.toString()
        val existing = dailyGoalDao.getByDate(dateKey) ?: DailyGoalEntity(
            date = dateKey,
            targetMl = calculateDailyGoal(prefs, isTrainingDay = false, isHotWeather = false),
            isTrainingDay = false,
            isHotWeather = false
        )
        val toggled = transform(existing)
        val recalculatedTarget = calculateDailyGoal(
            preferences = prefs,
            isTrainingDay = toggled.isTrainingDay,
            isHotWeather = toggled.isHotWeather
        )
        dailyGoalDao.upsert(toggled.copy(targetMl = recalculatedTarget))
        onHydrationDataChanged()
    }

    suspend fun updateProfileAndRecalculateToday(
        weightKg: Float,
        mlPerKgFactor: Int,
        minFloorMl: Int,
        trainingBonusMl: Int,
        heatBonusMl: Int,
        today: LocalDate = LocalDate.now()
    ) {
        preferencesDataStore.updateProfileSettings(
            weightKg = weightKg,
            mlPerKgFactor = mlPerKgFactor,
            minFloorMl = minFloorMl,
            trainingBonusMl = trainingBonusMl,
            heatBonusMl = heatBonusMl
        )
        val prefs = preferencesDataStore.getSnapshot()
        val dateKey = today.toString()
        val existingToday = dailyGoalDao.getByDate(dateKey)
        val isTraining = existingToday?.isTrainingDay ?: false
        val isHot = existingToday?.isHotWeather ?: false
        val newTarget = calculateDailyGoal(
            preferences = prefs,
            isTrainingDay = isTraining,
            isHotWeather = isHot
        )
        dailyGoalDao.upsert(
            DailyGoalEntity(
                date = dateKey,
                targetMl = newTarget,
                isTrainingDay = isTraining,
                isHotWeather = isHot
            )
        )
        onHydrationDataChanged()
    }

    suspend fun updateNotificationSettings(
        enabled: Boolean,
        startTime: String,
        endTime: String,
        intervalMinutes: Int
    ) {
        preferencesDataStore.updateNotificationSettings(
            enabled = enabled,
            startTime = startTime,
            endTime = endTime,
            intervalMinutes = intervalMinutes
        )
    }

    suspend fun logPresetIntake(
        preset: DrinkPreset,
        today: LocalDate = LocalDate.now(),
        timestamp: Long = System.currentTimeMillis()
    ): Long {
        ensureInitializedForToday(today)
        val id = intakeLogDao.insert(
            IntakeLogEntity(
                date = today.toString(),
                timestamp = timestamp,
                drinkName = preset.name,
                totalVolumeMl = preset.totalVolumeMl,
                effectiveHydrationMl = preset.effectiveHydrationMl
            )
        )
        onHydrationDataChanged()
        return id
    }

    suspend fun logPresetById(
        presetId: Long,
        today: LocalDate = LocalDate.now(),
        timestamp: Long = System.currentTimeMillis()
    ): Long? {
        ensureInitializedForToday(today)
        val entity = drinkPresetDao.getById(presetId) ?: return null
        val components = converters.toDrinkComponents(entity.componentsJson)
        val totals = calculateHydration(components)
        val id = intakeLogDao.insert(
            IntakeLogEntity(
                date = today.toString(),
                timestamp = timestamp,
                drinkName = entity.name,
                totalVolumeMl = totals.totalVolumeMl,
                effectiveHydrationMl = totals.effectiveHydrationMl
            )
        )
        onHydrationDataChanged()
        return id
    }

    suspend fun getPresetsSnapshot(): List<DrinkPreset> {
        ensureInitializedForToday(LocalDate.now())
        return drinkPresetDao.getAllSnapshot().map { entity ->
            val components = converters.toDrinkComponents(entity.componentsJson)
            val totals = calculateHydration(components)
            DrinkPreset(
                id = entity.id,
                name = entity.name,
                iconName = entity.iconName,
                components = components,
                totalVolumeMl = totals.totalVolumeMl,
                effectiveHydrationMl = totals.effectiveHydrationMl
            )
        }
    }

    suspend fun logQuickWaterIntake(
        volumeMl: Int,
        today: LocalDate = LocalDate.now(),
        timestamp: Long = System.currentTimeMillis()
    ): Long {
        val safeVolume = volumeMl.coerceAtLeast(1)
        ensureInitializedForToday(today)
        val id = intakeLogDao.insert(
            IntakeLogEntity(
                date = today.toString(),
                timestamp = timestamp,
                drinkName = "Agua $safeVolume ml",
                totalVolumeMl = safeVolume,
                effectiveHydrationMl = safeVolume
            )
        )
        onHydrationDataChanged()
        return id
    }

    suspend fun restoreIntakeLog(log: IntakeLogEntity): Long {
        val id = intakeLogDao.insert(log)
        onHydrationDataChanged()
        return id
    }

    suspend fun deleteIntakeLog(id: Long) {
        intakeLogDao.deleteById(id)
        onHydrationDataChanged()
    }

    suspend fun getTodayWidgetSnapshot(today: LocalDate = LocalDate.now()): WidgetHydrationSnapshot {
        ensureInitializedForToday(today)
        val dateKey = today.toString()
        val prefs = preferencesDataStore.getSnapshot()
        val todayGoal = dailyGoalDao.getByDate(dateKey)
        val targetMl = todayGoal?.targetMl ?: calculateDailyGoal(
            preferences = prefs,
            isTrainingDay = false,
            isHotWeather = false
        )
        val effectiveMl = intakeLogDao.getEffectiveHydrationSumForDate(dateKey)
        val totalMl = intakeLogDao.getTotalVolumeSumForDate(dateKey)

        val goalsByDate = dailyGoalDao.getAllSnapshot().associate { LocalDate.parse(it.date) to it.targetMl }
        val effectiveByDate = intakeLogDao.getAllDailyTotalsSnapshot().associate {
            LocalDate.parse(it.date) to it.effectiveHydrationMl
        }
        val streakDays = calculateStreak(
            today = today,
            goalsByDate = goalsByDate,
            effectiveByDate = effectiveByDate
        )

        val presetSlots = WidgetPresetMapper.mapToSlots(
            presets = getPresetsSnapshot(),
            configuredPresetIds = prefs.widgetPresetIds,
            maxSlots = WidgetPresetMapper.DEFAULT_SLOT_COUNT
        )

        return WidgetHydrationSnapshot(
            dateKey = dateKey,
            effectiveHydrationMl = effectiveMl,
            totalVolumeMl = totalMl,
            targetMl = targetMl,
            streakDays = streakDays,
            presetSlots = presetSlots
        )
    }

    suspend fun getLastIntakeTimestampForDate(today: LocalDate = LocalDate.now()): Long? {
        return intakeLogDao.getLastTimestampForDate(today.toString())
    }

    suspend fun getLastReminderSentMillis(): Long? {
        return preferencesDataStore.getLastReminderSentMillis()
    }

    suspend fun recordReminderSent(timestampMillis: Long) {
        preferencesDataStore.setLastReminderSentMillis(timestampMillis)
    }

    suspend fun savePreset(
        id: Long?,
        name: String,
        iconName: String,
        components: List<DrinkComponent>
    ): Long {
        val sanitizedName = name.trim()
        val componentsJson = converters.fromDrinkComponents(components)
        val savedId = if (id == null || id <= 0L) {
            drinkPresetDao.insert(
                DrinkPresetEntity(
                    name = sanitizedName,
                    iconName = iconName,
                    componentsJson = componentsJson
                )
            )
        } else {
            drinkPresetDao.update(
                DrinkPresetEntity(
                    id = id,
                    name = sanitizedName,
                    iconName = iconName,
                    componentsJson = componentsJson
                )
            )
            id
        }
        onHydrationDataChanged()
        return savedId
    }

    suspend fun updateWidgetPresetIds(slotIds: List<Long?>) {
        val availablePresets = getPresetsSnapshot()
        val resolvedIds = WidgetPresetMapper.resolveSlotPresets(
            availablePresets = availablePresets,
            configuredPresetIds = slotIds,
            maxSlots = WidgetPresetMapper.DEFAULT_SLOT_COUNT
        ).map { it.id }
        preferencesDataStore.updateWidgetPresetIds(resolvedIds)
        onHydrationDataChanged()
    }

    suspend fun syncWidgetSlotsWithAvailablePresets() {
        val configuredIds = preferencesDataStore.getWidgetPresetIds()
        if (configuredIds.isEmpty()) {
            onHydrationDataChanged()
            return
        }
        val resolvedIds = WidgetPresetMapper.resolveSlotPresets(
            availablePresets = getPresetsSnapshot(),
            configuredPresetIds = configuredIds,
            maxSlots = WidgetPresetMapper.DEFAULT_SLOT_COUNT
        ).map { it.id }
        val encodedCurrent = WidgetPresetMapper.encodeSlotIds(configuredIds)
        val encodedResolved = WidgetPresetMapper.encodeSlotIds(resolvedIds)
        if (encodedCurrent != encodedResolved) {
            preferencesDataStore.updateWidgetPresetIds(resolvedIds)
        }
        onHydrationDataChanged()
    }

    suspend fun deletePreset(id: Long) {
        drinkPresetDao.deleteById(id)
        val configuredIds = preferencesDataStore.getWidgetPresetIds()
        if (id in configuredIds) {
            val resolvedIds = WidgetPresetMapper.resolveSlotPresets(
                availablePresets = getPresetsSnapshot(),
                configuredPresetIds = configuredIds,
                maxSlots = WidgetPresetMapper.DEFAULT_SLOT_COUNT
            ).map { it.id }
            preferencesDataStore.updateWidgetPresetIds(resolvedIds)
        }
        onHydrationDataChanged()
    }

    private fun defaultPresetEntities(): List<DrinkPresetEntity> {
        return listOf(
            DrinkPresetEntity(
                name = "Vaso de Agua",
                iconName = "water_glass",
                componentsJson = converters.fromDrinkComponents(
                    listOf(DrinkComponent(category = BeverageCategory.AGUA, volumeMl = 200))
                )
            ),
            DrinkPresetEntity(
                name = "Botella de Agua",
                iconName = "water_bottle",
                componentsJson = converters.fromDrinkComponents(
                    listOf(DrinkComponent(category = BeverageCategory.AGUA, volumeMl = 500))
                )
            ),
            DrinkPresetEntity(
                name = "Café solo",
                iconName = "coffee",
                componentsJson = converters.fromDrinkComponents(
                    listOf(DrinkComponent(category = BeverageCategory.CAFE, volumeMl = 100))
                )
            ),
            DrinkPresetEntity(
                name = "Batido Post-Entreno",
                iconName = "shake",
                componentsJson = converters.fromDrinkComponents(
                    listOf(
                        DrinkComponent(category = BeverageCategory.AGUA, volumeMl = 400),
                        DrinkComponent(category = BeverageCategory.CAFE, volumeMl = 100)
                    )
                )
            )
        )
    }
}
