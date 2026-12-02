package com.hydrotrack.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hydrotrack.app.data.local.entity.DrinkPresetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DrinkPresetDao {

    @Query("SELECT * FROM drink_presets ORDER BY id ASC")
    fun observeAll(): Flow<List<DrinkPresetEntity>>

    @Query("SELECT * FROM drink_presets ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<DrinkPresetEntity>

    @Query("SELECT * FROM drink_presets WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DrinkPresetEntity?

    @Query("SELECT COUNT(*) FROM drink_presets")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: DrinkPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<DrinkPresetEntity>)

    @Update
    suspend fun update(preset: DrinkPresetEntity)

    @Query("DELETE FROM drink_presets WHERE id = :id")
    suspend fun deleteById(id: Long)
}
