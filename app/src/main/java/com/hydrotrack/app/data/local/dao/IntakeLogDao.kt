package com.hydrotrack.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hydrotrack.app.data.local.entity.IntakeLogEntity
import kotlinx.coroutines.flow.Flow

data class DailyIntakeSummaryRow(
    val date: String,
    val totalVolumeMl: Int,
    val effectiveHydrationMl: Int
)

@Dao
interface IntakeLogDao {

    @Query("SELECT * FROM intake_logs WHERE date = :date ORDER BY timestamp DESC, id DESC")
    fun observeByDate(date: String): Flow<List<IntakeLogEntity>>

    @Query(
        """
        SELECT date,
               SUM(totalVolumeMl) AS totalVolumeMl,
               SUM(effectiveHydrationMl) AS effectiveHydrationMl
        FROM intake_logs
        WHERE date >= :fromDate
        GROUP BY date
        ORDER BY date ASC
        """
    )
    fun observeDailyTotalsFrom(fromDate: String): Flow<List<DailyIntakeSummaryRow>>

    @Query(
        """
        SELECT date,
               SUM(totalVolumeMl) AS totalVolumeMl,
               SUM(effectiveHydrationMl) AS effectiveHydrationMl
        FROM intake_logs
        GROUP BY date
        ORDER BY date ASC
        """
    )
    fun observeAllDailyTotals(): Flow<List<DailyIntakeSummaryRow>>

    @Query("SELECT COALESCE(SUM(effectiveHydrationMl), 0) FROM intake_logs WHERE date = :date")
    suspend fun getEffectiveHydrationSumForDate(date: String): Int

    @Query("SELECT COALESCE(SUM(totalVolumeMl), 0) FROM intake_logs WHERE date = :date")
    suspend fun getTotalVolumeSumForDate(date: String): Int

    @Query("SELECT MAX(timestamp) FROM intake_logs WHERE date = :date")
    suspend fun getLastTimestampForDate(date: String): Long?

    @Query(
        """
        SELECT date,
               SUM(totalVolumeMl) AS totalVolumeMl,
               SUM(effectiveHydrationMl) AS effectiveHydrationMl
        FROM intake_logs
        GROUP BY date
        ORDER BY date ASC
        """
    )
    suspend fun getAllDailyTotalsSnapshot(): List<DailyIntakeSummaryRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: IntakeLogEntity): Long

    @Query("DELETE FROM intake_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}
