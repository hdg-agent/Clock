package com.hdg.clock.data.repository

import com.hdg.clock.data.local.AlarmDao
import com.hdg.clock.data.local.AlarmEntity
import com.hdg.clock.system.AlarmScheduler
import com.hdg.clock.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmRepository @Inject constructor(
    private val alarmDao: AlarmDao,
    private val alarmScheduler: AlarmScheduler,
    private val widgetUpdater: WidgetUpdater,
    private val clock: Clock,
) {
    fun observeAlarms(): Flow<List<AlarmEntity>> = alarmDao.observeAll()

    suspend fun getAlarm(id: Int): AlarmEntity? = alarmDao.getById(id)

    suspend fun saveAlarm(alarm: AlarmEntity): Long? {
        val toSave = if (alarm.id == 0 && alarm.createdAt == 0L) {
            alarm.copy(createdAt = clock.millis())
        } else {
            alarm
        }
        val id = if (toSave.id == 0) {
            alarmDao.insert(toSave).toInt()
        } else {
            alarmDao.update(toSave)
            toSave.id
        }
        val saved = toSave.copy(id = id)
        val triggerTime = if (saved.isEnabled) {
            alarmScheduler.schedule(saved)
        } else {
            alarmScheduler.cancel(saved.id)
            null
        }
        widgetUpdater.updateAll()
        return triggerTime
    }

    suspend fun setAlarmEnabled(id: Int, enabled: Boolean): Long? {
        alarmDao.setEnabled(id, enabled)
        val updated = alarmDao.getById(id)
        val triggerTime = if (updated != null && enabled) {
            alarmScheduler.schedule(updated)
        } else {
            alarmScheduler.cancel(id)
            null
        }
        widgetUpdater.updateAll()
        return triggerTime
    }

    suspend fun deleteAlarm(id: Int) {
        alarmScheduler.cancel(id)
        alarmDao.deleteById(id)
        widgetUpdater.updateAll()
    }

    suspend fun handleAlarmTriggered(alarmId: Int): AlarmEntity? {
        val alarm = alarmDao.getById(alarmId) ?: return null
        if (alarm.daysMask > 0 && alarm.isEnabled) {
            alarmScheduler.schedule(alarm)
            widgetUpdater.updateAll()
        }
        return alarm
    }

    suspend fun dismissAlarm(alarmId: Int) {
        val alarm = alarmDao.getById(alarmId) ?: return
        if (alarm.daysMask == 0) {
            alarmScheduler.cancel(alarm.id)
            if (alarm.oneShot) {
                alarmDao.deleteById(alarm.id)
            } else {
                alarmDao.setEnabled(alarm.id, false)
            }
            widgetUpdater.updateAll()
        }
    }

    suspend fun snoozeAlarm(alarmId: Int, snoozeMinutes: Int) {
        alarmScheduler.scheduleSnooze(alarmId, snoozeMinutes)
        widgetUpdater.updateAll()
    }

    suspend fun skipNextOccurrence(alarmId: Int) {
        val alarm = alarmDao.getById(alarmId) ?: return
        if (alarm.daysMask == 0) {
            dismissAlarm(alarmId)
        } else {
            alarmScheduler.scheduleAfterSkip(alarm)
            widgetUpdater.updateAll()
        }
    }

    suspend fun rescheduleEnabledAlarms() {
        alarmDao.getEnabled().forEach { alarm ->
            alarmScheduler.schedule(alarm)
        }
        widgetUpdater.updateAll()
    }
}
