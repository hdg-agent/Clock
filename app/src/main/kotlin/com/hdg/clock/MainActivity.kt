package com.hdg.clock

import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.preferences.ClockPreferencesData
import com.hdg.clock.system.AlarmScheduler
import com.hdg.clock.ui.navigation.ClockTab
import com.hdg.clock.ui.theme.ClockTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var preferences: ClockPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val startTab = resolveStartTab(intent)

        setContent {
            val prefs by preferences.settings.collectAsStateWithLifecycle(
                initialValue = ClockPreferencesData(),
            )
            ClockTheme(
                themeMode = prefs.themeMode,
                useDynamicColor = prefs.useDynamicColor,
            ) {
                ClockAppShell(startTab = startTab)
            }
        }
    }

    private fun resolveStartTab(intent: Intent?): ClockTab {
        return when (intent?.action) {
            AlarmClock.ACTION_SHOW_ALARMS, AlarmClock.ACTION_SET_ALARM -> ClockTab.ALARM
            AlarmClock.ACTION_SHOW_TIMERS, AlarmClock.ACTION_SET_TIMER -> ClockTab.TIMER
            else -> ClockTab.fromLaunchExtra(
                intent?.getStringExtra(AlarmScheduler.EXTRA_OPEN_TAB),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClockAppShell(
    startTab: ClockTab,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: startTab.route
    val showBottomBar = currentRoute != ClockTab.SETTINGS_ROUTE

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (showBottomBar) {
                val activeTab = ClockTab.entries.firstOrNull { it.route == currentRoute }
                    ?: startTab
                TopAppBar(
                    title = { Text(text = stringResource(activeTab.labelRes)) },
                    actions = {
                        IconButton(
                            onClick = { navController.navigate(ClockTab.SETTINGS_ROUTE) },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.settings),
                            )
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    ClockTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes),
                                )
                            },
                            label = { Text(text = stringResource(tab.labelRes)) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startTab.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            ClockTab.entries.forEach { tab ->
                composable(tab.route) {
                    TabPlaceholderScreen(title = stringResource(tab.labelRes))
                }
            }
            composable(ClockTab.SETTINGS_ROUTE) {
                TabPlaceholderScreen(title = stringResource(R.string.settings))
            }
        }
    }
}

@Composable
private fun TabPlaceholderScreen(
    title: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
        )
    }
}
