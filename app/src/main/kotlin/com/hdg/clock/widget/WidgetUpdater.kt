package com.hdg.clock.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.hdg.clock.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetUpdater @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun updateAll() {
        val manager = AppWidgetManager.getInstance(context) ?: return
        updateProvider(manager, DigitalClockWidgetProvider::class.java)
        updateProvider(manager, AnalogClockWidgetProvider::class.java)
        val alarmIds = updateProvider(manager, AlarmsWidgetProvider::class.java)
        if (alarmIds.isNotEmpty()) {
            manager.notifyAppWidgetViewDataChanged(alarmIds, R.id.widget_alarms_list)
        }
    }

    private fun updateProvider(manager: AppWidgetManager, providerClass: Class<*>): IntArray {
        val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
        if (ids.isEmpty()) return ids
        val intent = Intent(context, providerClass).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        context.sendBroadcast(intent)
        return ids
    }
}
