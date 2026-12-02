package com.hydrotrack.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_goals")
data class DailyGoalEntity(
    @PrimaryKey
    val date: String,
    val targetMl: Int,
    val isTrainingDay: Boolean,
    val isHotWeather: Boolean
)
