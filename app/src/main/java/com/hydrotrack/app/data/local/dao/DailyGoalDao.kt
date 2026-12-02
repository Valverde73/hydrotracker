package com.hydrotrack.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hydrotrack.app.data.local.entity.DailyGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyGoalDao {

    @Query("SELECT * FROM daily_goals WHERE date = :date LIMIT 1")
    fun observeByDate(date: String): Flow<DailyGoalEntity?>

    @Query("SELECT * FROM daily_goals WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): DailyGoalEntity?

    @Query("SELECT * FROM daily_goals WHERE date >= :fromDate ORDER BY date ASC")
    fun observeFromDate(fromDate: String): Flow<List<DailyGoalEntity>>

    @Query("SELECT * FROM daily_goals ORDER BY date ASC")
    fun observeAll(): Flow<List<DailyGoalEntity>>

    @Query("SELECT * FROM daily_goals ORDER BY date ASC")
    suspend fun getAllSnapshot(): List<DailyGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: DailyGoalEntity)
}
