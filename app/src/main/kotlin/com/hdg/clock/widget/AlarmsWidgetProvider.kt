package com.hdg.clock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.hdg.clock.MainActivity
import com.hdg.clock.R
import com.hdg.clock.data.local.AlarmEntity
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.preferences.ClockPreferencesData
import com.hdg.clock.data.repository.AlarmRepository
import com.hdg.clock.domain.AlarmWidgetSorter
import com.hdg.clock.domain.DayOfWeekBit
import com.hdg.clock.domain.TimeFormatters
import com.hdg.clock.system.AlarmScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

private const val MAX_ALPHA = 255
private const val PERCENT_MAX = 100
private const val STATIC_SURFACE_COLOR = 0xFF1E293B.toInt()
private const val STATIC_TEXT_COLOR = 0xFFF8FAFC.toInt()
private const val STATIC_ACCENT_COLOR = 0xFFA5B4FC.toInt()
private const val TOGGLE_ON_TEXT_COLOR = 0xFF0F172A.toInt()
private const val DISABLED_ALPHA_TEXT_COLOR = 0x9994A3B8.toInt()
private const val MAX_ALARM_SLOTS = 4
private const val TOGGLE_REQUEST_BASE = 40_000
private const val OPEN_ALARMS_REQUEST_CODE = 40_500

private data class AlarmSlotIds(
    val rowId: Int,
    val contentId: Int,
    val timeId: Int,
    val subtitleId: Int,
    val toggleId: Int,
)

private val ALARM_SLOTS = listOf(
    AlarmSlotIds(
        rowId = R.id.widget_alarm_row_0,
        contentId = R.id.widget_alarm_content_0,
        timeId = R.id.widget_alarm_time_0,
        subtitleId = R.id.widget_alarm_subtitle_0,
        toggleId = R.id.widget_alarm_toggle_0,
    ),
    AlarmSlotIds(
        rowId = R.id.widget_alarm_row_1,
        contentId = R.id.widget_alarm_content_1,
        timeId = R.id.widget_alarm_time_1,
        subtitleId = R.id.widget_alarm_subtitle_1,
        toggleId = R.id.widget_alarm_toggle_1,
    ),
    AlarmSlotIds(
        rowId = R.id.widget_alarm_row_2,
        contentId = R.id.widget_alarm_content_2,
        timeId = R.id.widget_alarm_time_2,
        subtitleId = R.id.widget_alarm_subtitle_2,
        toggleId = R.id.widget_alarm_toggle_2,
    ),
    AlarmSlotIds(
        rowId = R.id.widget_alarm_row_3,
        contentId = R.id.widget_alarm_content_3,
        timeId = R.id.widget_alarm_time_3,
        subtitleId = R.id.widget_alarm_subtitle_3,
        toggleId = R.id.widget_alarm_toggle_3,
    ),
)

@AndroidEntryPoint
class AlarmsWidgetProvider : AppWidgetProvider() {

    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var preferences: ClockPreferences
    @Inject lateinit var clock: Clock

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_ALARM) {
            val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
            val newEnabled = intent.getBooleanExtra(EXTRA_NEW_ENABLED, false)
            if (alarmId != -1) {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        alarmRepository.setAlarmEnabled(alarmId, newEnabled)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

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
                val allAlarms = alarmRepository.observeAlarms().first()
                val now = ZonedDateTime.now(clock.withZone(ZoneId.systemDefault()))
                val topAlarms = AlarmWidgetSorter.selectTopAlarms(allAlarms, now, MAX_ALARM_SLOTS)
                renderWidgets(context, appWidgetManager, appWidgetIds, prefs, topAlarms)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_ALARM = "com.hdg.clock.widget.ACTION_TOGGLE_ALARM"
        const val EXTRA_ALARM_ID = "extra_widget_alarm_id"
        const val EXTRA_NEW_ENABLED = "extra_widget_new_enabled"
    }
}

private fun renderWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    prefs: ClockPreferencesData,
    alarms: List<AlarmEntity>,
) {
    val openAlarmsIntent = PendingIntent.getActivity(
        context,
        OPEN_ALARMS_REQUEST_CODE,
        Intent(context, MainActivity::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_OPEN_TAB, AlarmScheduler.TAB_ALARM)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val use24Hour = prefs.use24HourFormat ?: DateFormat.is24HourFormat(context)
    val alpha = (prefs.widgetTransparencyPercent.coerceIn(0, PERCENT_MAX) * MAX_ALPHA) / PERCENT_MAX
    val surfaceColor = resolveColor(
        context,
        prefs.widgetUseDynamicColor,
        R.color.widget_surface_color,
        STATIC_SURFACE_COLOR,
    )
    val textColor = resolveColor(
        context,
        prefs.widgetUseDynamicColor,
        R.color.widget_text_color,
        STATIC_TEXT_COLOR,
    )
    val accentColor = resolveColor(
        context,
        prefs.widgetUseDynamicColor,
        R.color.widget_accent_color,
        STATIC_ACCENT_COLOR,
    )

    appWidgetIds.forEach { widgetId ->
        val views = RemoteViews(context.packageName, R.layout.widget_alarms).apply {
            setInt(R.id.widget_background, "setColorFilter", surfaceColor)
            setInt(R.id.widget_background, "setImageAlpha", alpha)
            setInt(R.id.widget_alarms_header_icon, "setColorFilter", accentColor)
            setTextColor(R.id.widget_alarms_title, textColor)
            setInt(R.id.widget_alarms_add, "setColorFilter", accentColor)
            setTextColor(R.id.widget_alarms_empty, textColor)
            setOnClickPendingIntent(R.id.widget_alarms_header, openAlarmsIntent)
            setOnClickPendingIntent(R.id.widget_alarms_add, openAlarmsIntent)
            setOnClickPendingIntent(R.id.widget_alarms_empty, openAlarmsIntent)
            setViewVisibility(R.id.widget_alarms_empty, if (alarms.isEmpty()) View.VISIBLE else View.GONE)

            ALARM_SLOTS.forEachIndexed { index, slot ->
                val alarm = alarms.getOrNull(index)
                if (alarm == null) {
                    setViewVisibility(slot.rowId, View.GONE)
                } else {
                    bindAlarmSlot(context, this, slot, alarm, use24Hour, textColor, openAlarmsIntent)
                }
            }
        }
        appWidgetManager.updateAppWidget(widgetId, views)
    }
}

private fun bindAlarmSlot(
    context: Context,
    views: RemoteViews,
    slot: AlarmSlotIds,
    alarm: AlarmEntity,
    use24Hour: Boolean,
    textColor: Int,
    openAlarmsIntent: PendingIntent,
) {
    val timeText = TimeFormatters.formatAlarmTime(alarm.hour, alarm.minute, use24Hour)
    val subtitle = buildAlarmSubtitle(context, alarm)
    val toggleIntent = PendingIntent.getBroadcast(
        context,
        TOGGLE_REQUEST_BASE + alarm.id,
        Intent(context, AlarmsWidgetProvider::class.java).apply {
            action = AlarmsWidgetProvider.ACTION_TOGGLE_ALARM
            data = "clock://widget/toggle/${alarm.id}".toUri()
            putExtra(AlarmsWidgetProvider.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmsWidgetProvider.EXTRA_NEW_ENABLED, !alarm.isEnabled)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    views.apply {
        setViewVisibility(slot.rowId, View.VISIBLE)
        setTextViewText(slot.timeId, timeText)
        setTextViewText(slot.subtitleId, subtitle)
        setTextColor(slot.timeId, if (alarm.isEnabled) textColor else DISABLED_ALPHA_TEXT_COLOR)
        setTextColor(slot.subtitleId, DISABLED_ALPHA_TEXT_COLOR)
        setOnClickPendingIntent(slot.contentId, openAlarmsIntent)
        setOnClickPendingIntent(slot.toggleId, toggleIntent)

        if (alarm.isEnabled) {
            setInt(slot.toggleId, "setBackgroundResource", R.drawable.widget_toggle_on)
            setTextViewText(slot.toggleId, context.getString(R.string.widget_toggle_on))
            setTextColor(slot.toggleId, TOGGLE_ON_TEXT_COLOR)
        } else {
            setInt(slot.toggleId, "setBackgroundResource", R.drawable.widget_toggle_off)
            setTextViewText(slot.toggleId, context.getString(R.string.widget_toggle_off))
            setTextColor(slot.toggleId, textColor)
        }
    }
}

private fun buildAlarmSubtitle(context: Context, alarm: AlarmEntity): String {
    val repeat = when {
        alarm.daysMask == 0 -> context.getString(R.string.alarm_once)
        DayOfWeekBit.isEveryDay(alarm.daysMask) -> context.getString(R.string.alarm_every_day)
        DayOfWeekBit.isWeekdays(alarm.daysMask) -> context.getString(R.string.alarm_weekdays)
        DayOfWeekBit.isWeekends(alarm.daysMask) -> context.getString(R.string.alarm_weekends)
        else -> DayOfWeekBit.shortNames(alarm.daysMask)
    }
    return if (alarm.label.isNotBlank()) "${alarm.label} • $repeat" else repeat
}

private fun resolveColor(
    context: Context,
    useDynamicColor: Boolean,
    colorRes: Int,
    fallbackColor: Int,
): Int {
    return if (useDynamicColor) {
        ContextCompat.getColor(context, colorRes)
    } else {
        fallbackColor
    }
}
