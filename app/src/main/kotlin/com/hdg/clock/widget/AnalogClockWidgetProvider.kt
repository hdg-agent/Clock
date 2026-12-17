package com.hdg.clock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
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
import javax.inject.Inject

private const val MAX_ALPHA = 255
private const val PERCENT_MAX = 100
private const val STATIC_SURFACE_COLOR = 0xFF1E293B.toInt()

@AndroidEntryPoint
class AnalogClockWidgetProvider : AppWidgetProvider() {

    @Inject lateinit var preferences: ClockPreferences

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
                updateWidgets(context, appWidgetManager, appWidgetIds, prefs)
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
    ) {
        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val alpha = (prefs.widgetTransparencyPercent.coerceIn(0, PERCENT_MAX) * MAX_ALPHA) / PERCENT_MAX
        val surfaceColor = if (prefs.widgetUseDynamicColor) {
            ContextCompat.getColor(context, R.color.widget_surface_color)
        } else {
            STATIC_SURFACE_COLOR
        }

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_analogue).apply {
                setOnClickPendingIntent(R.id.widget_root, openAppIntent)
                setInt(R.id.widget_background, "setColorFilter", surfaceColor)
                setInt(R.id.widget_background, "setImageAlpha", alpha)
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
