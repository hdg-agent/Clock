package com.hdg.clock.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "world_clocks")
data class WorldClockEntity(
    @PrimaryKey val zoneId: String,
    val cityName: String,
    val sortOrder: Int,
)
