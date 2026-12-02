package com.hydrotrack.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "intake_logs",
    indices = [Index(value = ["date"])]
)
data class IntakeLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val date: String,
    val timestamp: Long,
    val drinkName: String,
    val totalVolumeMl: Int,
    val effectiveHydrationMl: Int
)
