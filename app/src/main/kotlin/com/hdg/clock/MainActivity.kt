package com.hdg.clock

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.preferences.ClockPreferencesData
import com.hdg.clock.system.SystemIntentHandler
import com.hdg.clock.ui.alarm.AlarmScreen
import com.hdg.clock.ui.clock.ClockScreen
import com.hdg.clock.ui.navigation.ClockTab
import com.hdg.clock.ui.settings.SettingsScreen
import com.hdg.clock.ui.stopwatch.StopwatchScreen
import com.hdg.clock.ui.theme.ClockTheme
import com.hdg.clock.ui.timer.TimerScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var preferences: ClockPreferences
    @Inject lateinit var systemIntentHandler: SystemIntentHandler

    private var pendingTab by mutableStateOf<ClockTab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        processIntent(intent)

        setContent {
            val prefs by preferences.settings.collectAsStateWithLifecycle(
                initialValue = ClockPreferencesData(),
            )
            ClockTheme(
                themeMode = prefs.themeMode,
                useDynamicColor = prefs.useDynamicColor,
            ) {
                ClockAppShell(
                    pendingTab = pendingTab,
                    onConsumePendingTab = { pendingTab = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        processIntent(intent)
    }

    private fun processIntent(intent: Intent?) {
        lifecycleScope.launch {
            val target = systemIntentHandler.handle(intent)
            if (target != null) {
                pendingTab = target
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClockAppShell(
    pendingTab: ClockTab?,
    onConsumePendingTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ClockTab.CLOCK.route
    val showChrome = currentRoute != ClockTab.SETTINGS_ROUTE
    val currentOnConsume by rememberUpdatedState(onConsumePendingTab)

    LaunchedEffect(pendingTab) {
        if (pendingTab != null) {
            navigateToTab(navController, pendingTab)
            currentOnConsume()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (showChrome) {
                val activeTab = ClockTab.entries.firstOrNull { it.route == currentRoute }
                    ?: ClockTab.CLOCK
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
            if (showChrome) {
                NavigationBar {
                    ClockTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(navController, tab) },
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
            startDestination = ClockTab.CLOCK.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(ClockTab.CLOCK.route) {
                ClockScreen(onOpenAlarms = { navigateToTab(navController, ClockTab.ALARM) })
            }
            composable(ClockTab.ALARM.route) {
                AlarmScreen()
            }
            composable(ClockTab.TIMER.route) {
                TimerScreen()
            }
            composable(ClockTab.STOPWATCH.route) {
                StopwatchScreen()
            }
            composable(ClockTab.SETTINGS_ROUTE) {
                SettingsScreen(onNavigateBack = { navController.popBackStack() })
            }
        }
    }
}

private fun navigateToTab(navController: NavHostController, tab: ClockTab) {
    navController.navigate(tab.route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
