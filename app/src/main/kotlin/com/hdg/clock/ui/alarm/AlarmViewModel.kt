package com.hdg.clock.ui.alarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hdg.clock.data.local.AlarmEntity
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.repository.AlarmRepository
import com.hdg.clock.domain.AlarmScheduleCalculator
import com.hdg.clock.domain.TimeUntilAlarm
import com.hdg.clock.system.AlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.ZonedDateTime
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5000L
private const val MINUTE_TICK_MS = 15_000L
private const val DEFAULT_ALARM_HOUR = 7
private const val DEFAULT_ALARM_MINUTE = 0

data class AlarmListItem(
    val entity: AlarmEntity,
    val timeUntil: TimeUntilAlarm?,
)

data class AlarmUiState(
    val alarms: List<AlarmListItem> = emptyList(),
    val use24HourFormat: Boolean? = null,
    val canScheduleExactAlarms: Boolean = true,
    val editingAlarm: AlarmEntity? = null,
)

@HiltViewModel
class AlarmViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler,
    preferences: ClockPreferences,
    private val clock: Clock,
) : ViewModel() {

    private val editingAlarm = MutableStateFlow<AlarmEntity?>(null)
    private val exactAlarmGranted = MutableStateFlow(alarmScheduler.canScheduleExactAlarms())

    private val minuteTickFlow = flow {
        while (true) {
            emit(ZonedDateTime.now(clock))
            delay(MINUTE_TICK_MS)
        }
    }

    val uiState: StateFlow<AlarmUiState> = combine(
        alarmRepository.observeAlarms(),
        preferences.settings,
        editingAlarm,
        exactAlarmGranted,
        minuteTickFlow,
    ) { alarms, prefs, editing, canExact, now ->
        val items = alarms.map { entity ->
            val timeUntil = if (entity.isEnabled) {
                val trigger = AlarmScheduleCalculator.calculateNextTrigger(
                    hour = entity.hour,
                    minute = entity.minute,
                    daysMask = entity.daysMask,
                    now = now,
                )
                AlarmScheduleCalculator.timeUntil(now, trigger)
            } else {
                null
            }
            AlarmListItem(entity = entity, timeUntil = timeUntil)
        }
        AlarmUiState(
            alarms = items,
            use24HourFormat = prefs.use24HourFormat,
            canScheduleExactAlarms = canExact,
            editingAlarm = editing,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = AlarmUiState(canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms()),
    )

    fun refreshPermissions() {
        exactAlarmGranted.value = alarmScheduler.canScheduleExactAlarms()
    }

    fun startNewAlarm(defaultSoundTitle: String) {
        editingAlarm.value = AlarmEntity(
            id = 0,
            hour = DEFAULT_ALARM_HOUR,
            minute = DEFAULT_ALARM_MINUTE,
            daysMask = 0,
            isEnabled = true,
            label = "",
            soundUri = null,
            soundTitle = defaultSoundTitle,
            vibrate = true,
            oneShot = false,
            createdAt = clock.millis(),
        )
    }

    fun editAlarm(alarm: AlarmEntity) {
        editingAlarm.value = alarm
    }

    fun dismissEditor() {
        editingAlarm.value = null
    }

    fun toggleAlarm(id: Int, enabled: Boolean) {
        viewModelScope.launch {
            alarmRepository.setAlarmEnabled(id, enabled)
        }
    }

    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            alarmRepository.saveAlarm(alarm)
            editingAlarm.value = null
        }
    }

    fun deleteAlarm(id: Int) {
        viewModelScope.launch {
            alarmRepository.deleteAlarm(id)
            editingAlarm.value = null
        }
    }
}
