package com.hdg.clock.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.preferences.ClockPreferencesData
import com.hdg.clock.data.preferences.ThemeMode
import com.hdg.clock.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5000L

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: ClockPreferences,
    private val widgetUpdater: WidgetUpdater,
) : ViewModel() {

    val settings: StateFlow<ClockPreferencesData> = preferences.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = ClockPreferencesData(),
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferences.setUseDynamicColor(enabled) }
    }

    fun setShowSeconds(show: Boolean) {
        viewModelScope.launch { preferences.setShowSeconds(show) }
    }

    fun setUse24HourFormat(use24Hour: Boolean?) {
        viewModelScope.launch {
            preferences.setUse24HourFormat(use24Hour)
            widgetUpdater.updateAll()
        }
    }

    fun setSnoozeDurationMinutes(minutes: Int) {
        viewModelScope.launch { preferences.setSnoozeDurationMinutes(minutes) }
    }

    fun setAlarmTimeoutSeconds(seconds: Int) {
        viewModelScope.launch { preferences.setAlarmTimeoutSeconds(seconds) }
    }

    fun setGradualVolumeIncrease(enabled: Boolean) {
        viewModelScope.launch { preferences.setGradualVolumeIncrease(enabled) }
    }

    fun setTimerTimeoutSeconds(seconds: Int) {
        viewModelScope.launch { preferences.setTimerTimeoutSeconds(seconds) }
    }
}
