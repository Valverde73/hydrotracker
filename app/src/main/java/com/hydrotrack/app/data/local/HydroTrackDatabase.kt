package com.hydrotrack.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.hydrotrack.app.data.local.dao.DailyGoalDao
import com.hydrotrack.app.data.local.dao.DrinkPresetDao
import com.hydrotrack.app.data.local.dao.IntakeLogDao
import com.hydrotrack.app.data.local.entity.DailyGoalEntity
import com.hydrotrack.app.data.local.entity.DrinkPresetEntity
import com.hydrotrack.app.data.local.entity.IntakeLogEntity

@Database(
    entities = [
        DailyGoalEntity::class,
        IntakeLogEntity::class,
        DrinkPresetEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(HydroTrackConverters::class)
abstract class HydroTrackDatabase : RoomDatabase() {
    abstract fun dailyGoalDao(): DailyGoalDao
    abstract fun intakeLogDao(): IntakeLogDao
    abstract fun drinkPresetDao(): DrinkPresetDao
}
