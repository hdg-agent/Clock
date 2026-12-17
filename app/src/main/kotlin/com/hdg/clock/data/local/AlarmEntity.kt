package com.hdg.clock.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val daysMask: Int,
    val isEnabled: Boolean,
    val label: String,
    val soundUri: String?,
    val soundTitle: String,
    val vibrate: Boolean,
    val oneShot: Boolean,
    val createdAt: Long,
)
