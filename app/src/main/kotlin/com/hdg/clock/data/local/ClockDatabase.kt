package com.hdg.clock.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        AlarmEntity::class,
        TimerEntity::class,
        WorldClockEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class ClockDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun timerDao(): TimerDao
    abstract fun worldClockDao(): WorldClockDao
}
