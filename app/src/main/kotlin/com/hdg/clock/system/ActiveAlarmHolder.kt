package com.hdg.clock.system

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActiveAlarmHolder @Inject constructor() {
    private val _activeAlarmId = MutableStateFlow<Int?>(null)
    val activeAlarmId: StateFlow<Int?> = _activeAlarmId.asStateFlow()

    fun setActiveAlarm(alarmId: Int?) {
        _activeAlarmId.value = alarmId
    }
}
