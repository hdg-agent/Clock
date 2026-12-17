package com.hdg.clock.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.clockDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "clock_preferences",
)

@Singleton
class ClockPreferences @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    val settings: Flow<ClockPreferencesData> = context.clockDataStore.data.map { prefs ->
        val defaults = ClockPreferencesData()
        val themeName = prefs[KEY_THEME_MODE] ?: defaults.themeMode.name
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM
        ClockPreferencesData(
            themeMode = themeMode,
            useDynamicColor = prefs[KEY_USE_DYNAMIC_COLOR] ?: defaults.useDynamicColor,
            use24HourFormat = prefs[KEY_USE_24H_FORMAT],
            showSeconds = prefs[KEY_SHOW_SECONDS] ?: defaults.showSeconds,
            snoozeDurationMinutes = prefs[KEY_SNOOZE_MINUTES] ?: defaults.snoozeDurationMinutes,
            alarmTimeoutSeconds = prefs[KEY_ALARM_TIMEOUT_SECS] ?: defaults.alarmTimeoutSeconds,
            gradualVolumeIncrease = prefs[KEY_GRADUAL_VOLUME] ?: defaults.gradualVolumeIncrease,
            timerTimeoutSeconds = prefs[KEY_TIMER_TIMEOUT_SECS] ?: defaults.timerTimeoutSeconds,
            widgetTransparencyPercent = prefs[KEY_WIDGET_TRANSPARENCY]
                ?: defaults.widgetTransparencyPercent,
            widgetUseDynamicColor = prefs[KEY_WIDGET_DYNAMIC_COLOR]
                ?: defaults.widgetUseDynamicColor,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.clockDataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.clockDataStore.edit { it[KEY_USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setUse24HourFormat(use24Hour: Boolean?) {
        context.clockDataStore.edit { prefs ->
            if (use24Hour == null) {
                prefs.remove(KEY_USE_24H_FORMAT)
            } else {
                prefs[KEY_USE_24H_FORMAT] = use24Hour
            }
        }
    }

    suspend fun setShowSeconds(show: Boolean) {
        context.clockDataStore.edit { it[KEY_SHOW_SECONDS] = show }
    }

    suspend fun setSnoozeDurationMinutes(minutes: Int) {
        context.clockDataStore.edit { it[KEY_SNOOZE_MINUTES] = minutes }
    }

    suspend fun setAlarmTimeoutSeconds(seconds: Int) {
        context.clockDataStore.edit { it[KEY_ALARM_TIMEOUT_SECS] = seconds }
    }

    suspend fun setGradualVolumeIncrease(enabled: Boolean) {
        context.clockDataStore.edit { it[KEY_GRADUAL_VOLUME] = enabled }
    }

    suspend fun setTimerTimeoutSeconds(seconds: Int) {
        context.clockDataStore.edit { it[KEY_TIMER_TIMEOUT_SECS] = seconds }
    }

    suspend fun setWidgetTransparencyPercent(percent: Int) {
        context.clockDataStore.edit { it[KEY_WIDGET_TRANSPARENCY] = percent }
    }

    suspend fun setWidgetUseDynamicColor(enabled: Boolean) {
        context.clockDataStore.edit { it[KEY_WIDGET_DYNAMIC_COLOR] = enabled }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val KEY_USE_24H_FORMAT = booleanPreferencesKey("use_24h_format")
        val KEY_SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val KEY_SNOOZE_MINUTES = intPreferencesKey("snooze_duration_minutes")
        val KEY_ALARM_TIMEOUT_SECS = intPreferencesKey("alarm_timeout_seconds")
        val KEY_GRADUAL_VOLUME = booleanPreferencesKey("gradual_volume_increase")
        val KEY_TIMER_TIMEOUT_SECS = intPreferencesKey("timer_timeout_seconds")
        val KEY_WIDGET_TRANSPARENCY = intPreferencesKey("widget_transparency_percent")
        val KEY_WIDGET_DYNAMIC_COLOR = booleanPreferencesKey("widget_use_dynamic_color")
    }
}
