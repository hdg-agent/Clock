package com.hdg.clock.di

import android.content.Context
import androidx.room.Room
import com.hdg.clock.data.local.AlarmDao
import com.hdg.clock.data.local.ClockDatabase
import com.hdg.clock.data.local.TimerDao
import com.hdg.clock.data.local.WorldClockDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideClockDatabase(@ApplicationContext context: Context): ClockDatabase {
        return Room.databaseBuilder(
            context,
            ClockDatabase::class.java,
            "clock.db",
        ).build()
    }

    @Provides
    fun provideAlarmDao(database: ClockDatabase): AlarmDao = database.alarmDao()

    @Provides
    fun provideTimerDao(database: ClockDatabase): TimerDao = database.timerDao()

    @Provides
    fun provideWorldClockDao(database: ClockDatabase): WorldClockDao = database.worldClockDao()
}
