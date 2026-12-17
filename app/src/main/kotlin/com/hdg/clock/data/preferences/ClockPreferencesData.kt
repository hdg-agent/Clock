package com.hdg.clock.data.preferences

private const val DEFAULT_SNOOZE_MINUTES = 10
private const val DEFAULT_ALARM_TIMEOUT_SECONDS = 300
private const val DEFAULT_TIMER_TIMEOUT_SECONDS = 60
private const val DEFAULT_WIDGET_TRANSPARENCY_PERCENT = 80

data class ClockPreferencesData(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = true,
    val use24HourFormat: Boolean? = null,
    val showSeconds: Boolean = false,
    val snoozeDurationMinutes: Int = DEFAULT_SNOOZE_MINUTES,
    val alarmTimeoutSeconds: Int = DEFAULT_ALARM_TIMEOUT_SECONDS,
    val gradualVolumeIncrease: Boolean = true,
    val timerTimeoutSeconds: Int = DEFAULT_TIMER_TIMEOUT_SECONDS,
    val widgetTransparencyPercent: Int = DEFAULT_WIDGET_TRANSPARENCY_PERCENT,
    val widgetUseDynamicColor: Boolean = true,
)
