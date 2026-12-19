package com.hdg.clock.widget

import android.content.Context
import android.content.Intent
import android.os.Binder
import android.text.format.DateFormat
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.hdg.clock.R
import com.hdg.clock.data.local.AlarmEntity
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.preferences.ClockPreferencesData
import com.hdg.clock.data.repository.AlarmRepository
import com.hdg.clock.domain.AlarmWidgetSorter
import com.hdg.clock.domain.TimeFormatters
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

private const val STATIC_TEXT_COLOR = 0xFFF8FAFC.toInt()
private const val TOGGLE_ON_TEXT_COLOR = 0xFF0F172A.toInt()
private const val DISABLED_ALPHA_TEXT_COLOR = 0x9994A3B8.toInt()

@AndroidEntryPoint
class AlarmsWidgetService : RemoteViewsService() {

    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var preferences: ClockPreferences
    @Inject lateinit var clock: Clock

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return AlarmsRemoteViewsFactory(
            context = applicationContext,
            alarmRepository = alarmRepository,
            preferences = preferences,
            clock = clock,
        )
    }
}

private class AlarmsRemoteViewsFactory(
    private val context: Context,
    private val alarmRepository: AlarmRepository,
    private val preferences: ClockPreferences,
    private val clock: Clock,
) : RemoteViewsService.RemoteViewsFactory {

    private var alarms: List<AlarmEntity> = emptyList()
    private var prefs: ClockPreferencesData = ClockPreferencesData()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        val token = Binder.clearCallingIdentity()
        try {
            runBlocking {
                prefs = preferences.settings.first()
                val allAlarms = alarmRepository.observeAlarms().first()
                val now = ZonedDateTime.now(clock.withZone(ZoneId.systemDefault()))
                alarms = AlarmWidgetSorter.selectAllSorted(allAlarms, now)
            }
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    override fun onDestroy() {
        alarms = emptyList()
    }

    override fun getCount(): Int = alarms.size

    override fun getViewAt(position: Int): RemoteViews? {
        val alarm = alarms.getOrNull(position) ?: return null
        val use24Hour = prefs.use24HourFormat ?: DateFormat.is24HourFormat(context)
        val textColor = resolveWidgetColor(
            context,
            prefs.widgetUseDynamicColor,
            R.color.widget_text_color,
            STATIC_TEXT_COLOR,
        )
        val timeText = TimeFormatters.formatAlarmTime(alarm.hour, alarm.minute, use24Hour)
        val subtitle = buildAlarmSubtitle(context, alarm)

        val openFillIn = Intent().apply {
            putExtra(AlarmsWidgetProvider.EXTRA_ITEM_ACTION, AlarmsWidgetProvider.ITEM_ACTION_OPEN)
        }
        val toggleFillIn = Intent().apply {
            putExtra(AlarmsWidgetProvider.EXTRA_ITEM_ACTION, AlarmsWidgetProvider.ITEM_ACTION_TOGGLE)
            putExtra(AlarmsWidgetProvider.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmsWidgetProvider.EXTRA_NEW_ENABLED, !alarm.isEnabled)
        }

        return RemoteViews(context.packageName, R.layout.widget_alarm_item).apply {
            setTextViewText(R.id.widget_alarm_time, timeText)
            setTextViewText(R.id.widget_alarm_subtitle, subtitle)
            setTextColor(R.id.widget_alarm_time, if (alarm.isEnabled) textColor else DISABLED_ALPHA_TEXT_COLOR)
            setTextColor(R.id.widget_alarm_subtitle, DISABLED_ALPHA_TEXT_COLOR)
            setOnClickFillInIntent(R.id.widget_alarm_content, openFillIn)
            setOnClickFillInIntent(R.id.widget_alarm_toggle, toggleFillIn)

            if (alarm.isEnabled) {
                setInt(R.id.widget_alarm_toggle, "setBackgroundResource", R.drawable.widget_toggle_on)
                setTextViewText(R.id.widget_alarm_toggle, context.getString(R.string.widget_toggle_on))
                setTextColor(R.id.widget_alarm_toggle, TOGGLE_ON_TEXT_COLOR)
            } else {
                setInt(R.id.widget_alarm_toggle, "setBackgroundResource", R.drawable.widget_toggle_off)
                setTextViewText(R.id.widget_alarm_toggle, context.getString(R.string.widget_toggle_off))
                setTextColor(R.id.widget_alarm_toggle, textColor)
            }
        }
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = alarms.getOrNull(position)?.id?.toLong() ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
