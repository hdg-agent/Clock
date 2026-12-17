package com.hdg.clock.ui.stopwatch

import androidx.lifecycle.ViewModel
import com.hdg.clock.data.repository.StopwatchRepository
import com.hdg.clock.data.repository.StopwatchState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class StopwatchViewModel @Inject constructor(
    private val stopwatchRepository: StopwatchRepository,
) : ViewModel() {

    val state: StateFlow<StopwatchState> = stopwatchRepository.state

    fun startOrPause() = stopwatchRepository.startOrPause()

    fun lap() = stopwatchRepository.lap()

    fun reset() = stopwatchRepository.reset()
}
