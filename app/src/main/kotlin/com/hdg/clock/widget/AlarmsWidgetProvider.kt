package com.hdg.clock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.hdg.clock.MainActivity
import com.hdg.clock.R
import com.hdg.clock.data.local.AlarmEntity
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.preferences.ClockPreferencesData
import com.hdg.clock.data.repository.AlarmRepository
import com.hdg.clock.domain.DayOfWeekBit
import com.hdg.clock.system.AlarmScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val MAX_ALPHA = 255
private const val PERCENT_MAX = 100
private const val STATIC_SURFACE_COLOR = 0xFF1E293B.toInt()
private const val STATIC_TEXT_COLOR = 0xFFF8FAFC.toInt()
private const val STATIC_ACCENT_COLOR = 0xFFA5B4FC.toInt()
private const val OPEN_ALARMS_REQUEST_CODE = 40_500
private const val ITEM_TEMPLATE_REQUEST_CODE = 40_600

@AndroidEntryPoint
class AlarmsWidgetProvider : AppWidgetProvider() {

    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var preferences: ClockPreferences

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_ITEM_CLICK) {
            handleItemClick(context, intent)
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
                renderWidgets(context, appWidgetManager, appWidgetIds, prefs)
                appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_alarms_list)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleItemClick(context: Context, intent: Intent) {
        when (intent.getStringExtra(EXTRA_ITEM_ACTION)) {
            ITEM_ACTION_TOGGLE -> {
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
            ITEM_ACTION_OPEN -> {
                val openIntent = Intent(context, MainActivity::class.java).apply {
                    putExtra(AlarmScheduler.EXTRA_OPEN_TAB, AlarmScheduler.TAB_ALARM)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                context.startActivity(openIntent)
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_ITEM_CLICK = "com.hdg.clock.widget.ACTION_WIDGET_ITEM_CLICK"
        const val EXTRA_ITEM_ACTION = "extra_widget_item_action"
        const val ITEM_ACTION_OPEN = "open"
        const val ITEM_ACTION_TOGGLE = "toggle"
        const val EXTRA_ALARM_ID = "extra_widget_alarm_id"
        const val EXTRA_NEW_ENABLED = "extra_widget_new_enabled"
    }
}

private fun renderWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    prefs: ClockPreferencesData,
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
    val mutabilityFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        PendingIntent.FLAG_MUTABLE
    } else {
        0
    }
    val itemTemplatePendingIntent = PendingIntent.getBroadcast(
        context,
        ITEM_TEMPLATE_REQUEST_CODE,
        Intent(context, AlarmsWidgetProvider::class.java).apply {
            action = AlarmsWidgetProvider.ACTION_WIDGET_ITEM_CLICK
            setPackage(context.packageName)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or mutabilityFlag,
    )

    val alpha = (prefs.widgetTransparencyPercent.coerceIn(0, PERCENT_MAX) * MAX_ALPHA) / PERCENT_MAX
    val surfaceColor = resolveWidgetColor(
        context,
        prefs.widgetUseDynamicColor,
        R.color.widget_surface_color,
        STATIC_SURFACE_COLOR,
    )
    val textColor = resolveWidgetColor(
        context,
        prefs.widgetUseDynamicColor,
        R.color.widget_text_color,
        STATIC_TEXT_COLOR,
    )
    val accentColor = resolveWidgetColor(
        context,
        prefs.widgetUseDynamicColor,
        R.color.widget_accent_color,
        STATIC_ACCENT_COLOR,
    )

    appWidgetIds.forEach { widgetId ->
        val serviceIntent = Intent(context, AlarmsWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            data = "clock://widget/alarms/$widgetId".toUri()
        }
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
            setRemoteAdapter(R.id.widget_alarms_list, serviceIntent)
            setEmptyView(R.id.widget_alarms_list, R.id.widget_alarms_empty)
            setPendingIntentTemplate(R.id.widget_alarms_list, itemTemplatePendingIntent)
        }
        appWidgetManager.updateAppWidget(widgetId, views)
    }
}

internal fun buildAlarmSubtitle(context: Context, alarm: AlarmEntity): String {
    val repeat = when {
        alarm.daysMask == 0 -> context.getString(R.string.alarm_once)
        DayOfWeekBit.isEveryDay(alarm.daysMask) -> context.getString(R.string.alarm_every_day)
        DayOfWeekBit.isWeekdays(alarm.daysMask) -> context.getString(R.string.alarm_weekdays)
        DayOfWeekBit.isWeekends(alarm.daysMask) -> context.getString(R.string.alarm_weekends)
        else -> DayOfWeekBit.shortNames(alarm.daysMask)
    }
    return if (alarm.label.isNotBlank()) "${alarm.label} • $repeat" else repeat
}

internal fun resolveWidgetColor(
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
