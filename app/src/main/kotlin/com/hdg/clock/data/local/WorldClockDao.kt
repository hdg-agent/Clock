package com.hdg.clock.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorldClockDao {
    @Query("SELECT * FROM world_clocks ORDER BY sortOrder ASC, cityName ASC")
    fun observeAll(): Flow<List<WorldClockEntity>>

    @Query("SELECT COUNT(*) FROM world_clocks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(clock: WorldClockEntity)

    @Query("DELETE FROM world_clocks WHERE zoneId = :zoneId")
    suspend fun deleteByZoneId(zoneId: String)
}
