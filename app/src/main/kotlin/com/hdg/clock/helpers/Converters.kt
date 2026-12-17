package com.hdg.clock.helpers

import androidx.room.TypeConverter
import com.hdg.clock.extensions.gson.gson
import com.hdg.clock.models.StateWrapper
import com.hdg.clock.models.TimerState

class Converters {

    @TypeConverter
    fun jsonToTimerState(value: String?): TimerState {
        if (value.isNullOrEmpty()) return TimerState.Idle
        return try {
            gson.fromJson(value, StateWrapper::class.java).state
        } catch (e: Exception) {
            TimerState.Idle
        }
    }

    @TypeConverter
    fun timerStateToJson(state: TimerState) = gson.toJson(StateWrapper(state))
}
