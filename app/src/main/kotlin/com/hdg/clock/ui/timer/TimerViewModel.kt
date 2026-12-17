package com.hdg.clock.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hdg.clock.data.local.TimerEntity
import com.hdg.clock.data.repository.TimerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5000L

@HiltViewModel
class TimerViewModel @Inject constructor(
    private val timerRepository: TimerRepository,
) : ViewModel() {

    val timers: StateFlow<List<TimerEntity>> = timerRepository.observeTimers().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList(),
    )

    fun createTimer(durationMillis: Long, label: String = "", vibrate: Boolean = true) {
        if (durationMillis <= 0L) return
        viewModelScope.launch {
            timerRepository.createTimer(
                durationMillis = durationMillis,
                label = label.trim(),
                vibrate = vibrate,
                startImmediately = true,
            )
        }
    }

    fun startOrResume(timerId: Int) {
        viewModelScope.launch {
            timerRepository.startOrResume(timerId)
        }
    }

    fun pause(timerId: Int) {
        viewModelScope.launch {
            timerRepository.pause(timerId)
        }
    }

    fun addOneMinute(timerId: Int) {
        viewModelScope.launch {
            timerRepository.addOneMinute(timerId)
        }
    }

    fun reset(timerId: Int) {
        viewModelScope.launch {
            timerRepository.reset(timerId)
        }
    }

    fun deleteTimer(timerId: Int) {
        viewModelScope.launch {
            timerRepository.deleteTimer(timerId)
        }
    }
}
