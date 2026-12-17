package com.hdg.clock.data.repository

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.hdg.clock.data.local.TimerDao
import com.hdg.clock.data.local.TimerEntity
import com.hdg.clock.data.local.TimerStatus
import com.hdg.clock.di.ApplicationScope
import com.hdg.clock.system.service.TimerService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

private const val TICK_INTERVAL_MS = 200L
private const val ONE_MINUTE_MS = 60_000L

@Singleton
class TimerRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val timerDao: TimerDao,
    private val clock: Clock,
    @param:ApplicationScope private val appScope: CoroutineScope,
) {
    private var tickerJob: Job? = null

    fun observeTimers(): Flow<List<TimerEntity>> = timerDao.observeAll()

    suspend fun createTimer(
        durationMillis: Long,
        label: String = "",
        vibrate: Boolean = true,
        soundUri: String? = null,
        oneShot: Boolean = false,
        startImmediately: Boolean = true,
    ): Int {
        val nowElapsed = SystemClock.elapsedRealtime()
        val initialStatus = if (startImmediately) TimerStatus.RUNNING else TimerStatus.IDLE
        val entity = TimerEntity(
            label = label,
            durationMillis = durationMillis,
            remainingMillis = durationMillis,
            endTimeElapsedRealtime = if (startImmediately) nowElapsed + durationMillis else null,
            state = initialStatus.name,
            vibrate = vibrate,
            soundUri = soundUri,
            oneShot = oneShot,
            createdAt = clock.millis(),
        )
        val id = timerDao.insert(entity).toInt()
        if (startImmediately) {
            ensureTickerRunning()
            startTimerForegroundService(context)
        }
        return id
    }

    suspend fun startOrResume(timerId: Int) {
        val timer = timerDao.getById(timerId) ?: return
        val remaining = if (timer.state == TimerStatus.IDLE.name || timer.remainingMillis <= 0L) {
            timer.durationMillis
        } else {
            timer.remainingMillis
        }
        val endTime = SystemClock.elapsedRealtime() + remaining
        timerDao.update(
            timer.copy(
                remainingMillis = remaining,
                endTimeElapsedRealtime = endTime,
                state = TimerStatus.RUNNING.name,
            ),
        )
        ensureTickerRunning()
        startTimerForegroundService(context)
    }

    suspend fun pause(timerId: Int) {
        val timer = timerDao.getById(timerId) ?: return
        if (timer.state != TimerStatus.RUNNING.name) return
        val endTime = timer.endTimeElapsedRealtime
        val remaining = if (endTime == null) {
            timer.remainingMillis
        } else {
            (endTime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        }
        timerDao.update(
            timer.copy(
                remainingMillis = remaining,
                endTimeElapsedRealtime = null,
                state = TimerStatus.PAUSED.name,
            ),
        )
        checkStopTickerIfIdle()
    }

    suspend fun addOneMinute(timerId: Int) {
        val timer = timerDao.getById(timerId) ?: return
        val nowElapsed = SystemClock.elapsedRealtime()
        when (timer.state) {
            TimerStatus.RUNNING.name -> {
                val baseEnd = timer.endTimeElapsedRealtime ?: (nowElapsed + timer.remainingMillis)
                val newEnd = baseEnd + ONE_MINUTE_MS
                timerDao.update(
                    timer.copy(
                        durationMillis = timer.durationMillis + ONE_MINUTE_MS,
                        remainingMillis = (newEnd - nowElapsed).coerceAtLeast(0L),
                        endTimeElapsedRealtime = newEnd,
                    ),
                )
            }
            TimerStatus.FINISHED.name -> {
                val newEnd = nowElapsed + ONE_MINUTE_MS
                timerDao.update(
                    timer.copy(
                        durationMillis = ONE_MINUTE_MS,
                        remainingMillis = ONE_MINUTE_MS,
                        endTimeElapsedRealtime = newEnd,
                        state = TimerStatus.RUNNING.name,
                    ),
                )
                ensureTickerRunning()
            }
            else -> {
                timerDao.update(
                    timer.copy(
                        durationMillis = timer.durationMillis + ONE_MINUTE_MS,
                        remainingMillis = timer.remainingMillis + ONE_MINUTE_MS,
                    ),
                )
            }
        }
    }

    suspend fun reset(timerId: Int) {
        val timer = timerDao.getById(timerId) ?: return
        if (timer.oneShot) {
            timerDao.deleteById(timer.id)
        } else {
            timerDao.update(
                timer.copy(
                    remainingMillis = timer.durationMillis,
                    endTimeElapsedRealtime = null,
                    state = TimerStatus.IDLE.name,
                ),
            )
        }
        checkStopTickerIfIdle()
    }

    suspend fun dismissAllFinished() {
        val finished = timerDao.getByState(TimerStatus.FINISHED.name)
        finished.forEach { reset(it.id) }
    }

    suspend fun deleteTimer(timerId: Int) {
        timerDao.deleteById(timerId)
        checkStopTickerIfIdle()
    }

    private fun ensureTickerRunning() {
        if (tickerJob?.isActive == true) return
        tickerJob = appScope.launch {
            while (isActive) {
                val running = timerDao.getByState(TimerStatus.RUNNING.name)
                if (running.isEmpty()) {
                    tickerJob = null
                    break
                }
                val nowElapsed = SystemClock.elapsedRealtime()
                running.forEach { timer ->
                    val endTime = timer.endTimeElapsedRealtime ?: (nowElapsed + timer.remainingMillis)
                    val remaining = (endTime - nowElapsed).coerceAtLeast(0L)
                    if (remaining == 0L) {
                        timerDao.update(
                            timer.copy(
                                remainingMillis = 0L,
                                endTimeElapsedRealtime = null,
                                state = TimerStatus.FINISHED.name,
                            ),
                        )
                    } else if (remaining != timer.remainingMillis) {
                        timerDao.update(timer.copy(remainingMillis = remaining))
                    }
                }
                delay(TICK_INTERVAL_MS)
            }
        }
    }

    private suspend fun checkStopTickerIfIdle() {
        val running = timerDao.getByState(TimerStatus.RUNNING.name)
        if (running.isEmpty()) {
            tickerJob?.cancel()
            tickerJob = null
        }
    }
}

private fun startTimerForegroundService(context: Context) {
    val intent = Intent(context, TimerService::class.java).apply {
        action = TimerService.ACTION_START
    }
    try {
        context.startForegroundService(intent)
    } catch (_: IllegalStateException) {
        // Ignored if background start is restricted; running state remains persisted.
    }
}
