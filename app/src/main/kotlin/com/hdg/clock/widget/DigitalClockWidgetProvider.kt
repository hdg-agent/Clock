package com.hdg.clock.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.hdg.clock.MainActivity
import com.hdg.clock.R
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.preferences.ClockPreferencesData
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

private const val MAX_ALPHA = 255
private const val PERCENT_MAX = 100
private const val STATIC_SURFACE_COLOR = 0xFF1E293B.toInt()
private const val STATIC_TEXT_COLOR = 0xFFF8FAFC.toInt()
private const val STATIC_ACCENT_COLOR = 0xFFA5B4FC.toInt()

@AndroidEntryPoint
class DigitalClockWidgetProvider : AppWidgetProvider() {

    @Inject lateinit var preferences: ClockPreferences
    @Inject lateinit var alarmManager: AlarmManager

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = preferences.settings.first()
                updateWidgets(context, appWidgetManager, appWidgetIds, prefs, alarmManager)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        prefs: ClockPreferencesData,
        alarmManager: AlarmManager,
    ) {
        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val use24Hour = prefs.use24HourFormat ?: DateFormat.is24HourFormat(context)
        val nextAlarmText = formatNextAlarm(alarmManager, use24Hour)
        val alpha = (prefs.widgetTransparencyPercent.coerceIn(0, PERCENT_MAX) * MAX_ALPHA) / PERCENT_MAX

        val surfaceColor = if (prefs.widgetUseDynamicColor) {
            ContextCompat.getColor(context, R.color.widget_surface_color)
        } else {
            STATIC_SURFACE_COLOR
        }
        val textColor = if (prefs.widgetUseDynamicColor) {
            ContextCompat.getColor(context, R.color.widget_text_color)
        } else {
            STATIC_TEXT_COLOR
        }
        val accentColor = if (prefs.widgetUseDynamicColor) {
            ContextCompat.getColor(context, R.color.widget_accent_color)
        } else {
            STATIC_ACCENT_COLOR
        }

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_digital).apply {
                setOnClickPendingIntent(R.id.widget_root, openAppIntent)
                setInt(R.id.widget_background, "setColorFilter", surfaceColor)
                setInt(R.id.widget_background, "setImageAlpha", alpha)
                setTextColor(R.id.widget_clock, textColor)
                setTextColor(R.id.widget_date, textColor)
                setTextColor(R.id.widget_next_alarm, accentColor)
                setInt(R.id.widget_alarm_icon, "setColorFilter", accentColor)

                val clockFormat = if (use24Hour) "HH:mm" else "h:mm a"
                setCharSequence(R.id.widget_clock, "setFormat12Hour", clockFormat)
                setCharSequence(R.id.widget_clock, "setFormat24Hour", clockFormat)

                if (nextAlarmText != null) {
                    setViewVisibility(R.id.widget_alarm_row, View.VISIBLE)
                    setTextViewText(R.id.widget_next_alarm, nextAlarmText)
                } else {
                    setViewVisibility(R.id.widget_alarm_row, View.GONE)
                }
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private fun formatNextAlarm(alarmManager: AlarmManager, use24Hour: Boolean): String? {
        val triggerMillis = alarmManager.nextAlarmClock?.triggerTime ?: return null
        val zoned = ZonedDateTime.ofInstant(Instant.ofEpochMilli(triggerMillis), ZoneId.systemDefault())
        val pattern = if (use24Hour) "EEE HH:mm" else "EEE h:mm a"
        return zoned.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }
}
