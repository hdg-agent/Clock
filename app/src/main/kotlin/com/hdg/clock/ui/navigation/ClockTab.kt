package com.hdg.clock.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.HourglassFull
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.graphics.vector.ImageVector
import com.hdg.clock.R
import com.hdg.clock.system.AlarmScheduler

enum class ClockTab(
    val route: String,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CLOCK(
        route = "clock",
        labelRes = R.string.tab_clock,
        selectedIcon = Icons.Rounded.Schedule,
        unselectedIcon = Icons.Outlined.Schedule,
    ),
    ALARM(
        route = "alarm",
        labelRes = R.string.tab_alarm,
        selectedIcon = Icons.Rounded.Alarm,
        unselectedIcon = Icons.Outlined.Alarm,
    ),
    TIMER(
        route = "timer",
        labelRes = R.string.tab_timer,
        selectedIcon = Icons.Rounded.HourglassFull,
        unselectedIcon = Icons.Outlined.HourglassEmpty,
    ),
    STOPWATCH(
        route = "stopwatch",
        labelRes = R.string.tab_stopwatch,
        selectedIcon = Icons.Rounded.Timer,
        unselectedIcon = Icons.Outlined.Timer,
    ),
    ;

    companion object {
        const val SETTINGS_ROUTE = "settings"

        fun fromLaunchExtra(extra: String?): ClockTab {
            return when (extra) {
                AlarmScheduler.TAB_ALARM -> ALARM
                AlarmScheduler.TAB_TIMER -> TIMER
                AlarmScheduler.TAB_STOPWATCH -> STOPWATCH
                else -> CLOCK
            }
        }
    }
}
