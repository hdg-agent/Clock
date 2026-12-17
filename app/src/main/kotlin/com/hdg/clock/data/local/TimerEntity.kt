package com.hdg.clock.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TimerStatus {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED,
}

@Entity(tableName = "timers")
data class TimerEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val label: String,
    val durationMillis: Long,
    val remainingMillis: Long,
    val endTimeElapsedRealtime: Long?,
    val state: String,
    val vibrate: Boolean,
    val soundUri: String?,
    val oneShot: Boolean,
    val createdAt: Long,
)
