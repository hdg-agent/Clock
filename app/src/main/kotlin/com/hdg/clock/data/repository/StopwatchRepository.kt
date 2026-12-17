package com.hdg.clock.data.repository

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.hdg.clock.di.ApplicationScope
import com.hdg.clock.system.service.StopwatchService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

private const val STOPWATCH_TICK_MS = 50L

enum class StopwatchStatus {
    IDLE,
    RUNNING,
    PAUSED,
}

data class StopwatchLap(
    val number: Int,
    val lapMillis: Long,
    val totalMillis: Long,
)

data class StopwatchState(
    val status: StopwatchStatus = StopwatchStatus.IDLE,
    val elapsedMillis: Long = 0L,
    val currentLapMillis: Long = 0L,
    val laps: List<StopwatchLap> = emptyList(),
)

@Singleton
class StopwatchRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:ApplicationScope private val appScope: CoroutineScope,
) {
    private val _state = MutableStateFlow(StopwatchState())
    val state: StateFlow<StopwatchState> = _state.asStateFlow()

    private var startElapsedRealtime = 0L
    private var accumulatedTotalMillis = 0L
    private var lapStartElapsedRealtime = 0L
    private var accumulatedLapMillis = 0L
    private var tickerJob: Job? = null

    fun startOrPause() {
        val current = _state.value
        val now = SystemClock.elapsedRealtime()
        if (current.status != StopwatchStatus.RUNNING) {
            startElapsedRealtime = now
            lapStartElapsedRealtime = now
            _state.value = current.copy(status = StopwatchStatus.RUNNING)
            startTicker()
            startForegroundService()
        } else {
            tickerJob?.cancel()
            tickerJob = null
            accumulatedTotalMillis += now - startElapsedRealtime
            accumulatedLapMillis += now - lapStartElapsedRealtime
            _state.value = current.copy(
                status = StopwatchStatus.PAUSED,
                elapsedMillis = accumulatedTotalMillis,
                currentLapMillis = accumulatedLapMillis,
            )
        }
    }

    fun lap() {
        val current = _state.value
        if (current.status != StopwatchStatus.RUNNING) return
        val now = SystemClock.elapsedRealtime()
        val lapDuration = accumulatedLapMillis + (now - lapStartElapsedRealtime)
        val totalDuration = accumulatedTotalMillis + (now - startElapsedRealtime)
        val nextLap = StopwatchLap(
            number = current.laps.size + 1,
            lapMillis = lapDuration,
            totalMillis = totalDuration,
        )
        lapStartElapsedRealtime = now
        accumulatedLapMillis = 0L
        _state.value = current.copy(
            elapsedMillis = totalDuration,
            currentLapMillis = 0L,
            laps = listOf(nextLap) + current.laps,
        )
    }

    fun reset() {
        tickerJob?.cancel()
        tickerJob = null
        startElapsedRealtime = 0L
        accumulatedTotalMillis = 0L
        lapStartElapsedRealtime = 0L
        accumulatedLapMillis = 0L
        _state.value = StopwatchState()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = appScope.launch {
            while (isActive && _state.value.status == StopwatchStatus.RUNNING) {
                val now = SystemClock.elapsedRealtime()
                _state.value = _state.value.copy(
                    elapsedMillis = accumulatedTotalMillis + (now - startElapsedRealtime),
                    currentLapMillis = accumulatedLapMillis + (now - lapStartElapsedRealtime),
                )
                delay(STOPWATCH_TICK_MS)
            }
        }
    }

    private fun startForegroundService() {
        val intent = Intent(context, StopwatchService::class.java).apply {
            action = StopwatchService.ACTION_START
        }
        try {
            context.startForegroundService(intent)
        } catch (_: IllegalStateException) {
            // Safe fallback if launched from restricted background context.
        }
    }
}
