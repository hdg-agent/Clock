package com.hdg.clock

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.preferences.ClockPreferencesData
import com.hdg.clock.data.repository.AlarmRepository
import com.hdg.clock.system.ActiveAlarmHolder
import com.hdg.clock.system.AlarmScheduler
import com.hdg.clock.system.SystemIntentHandler
import com.hdg.clock.ui.alarm.AlarmRingingActivity
import com.hdg.clock.ui.alarm.AlarmScreen
import com.hdg.clock.ui.clock.ClockScreen
import com.hdg.clock.ui.navigation.ClockTab
import com.hdg.clock.ui.settings.SettingsScreen
import com.hdg.clock.ui.stopwatch.StopwatchScreen
import com.hdg.clock.ui.theme.ClockTheme
import com.hdg.clock.ui.timer.TimerScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val ROUTE_MAIN = "main"
private const val PARALLAX_DIVISOR = 4

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var preferences: ClockPreferences
    @Inject lateinit var systemIntentHandler: SystemIntentHandler
    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var activeAlarmHolder: ActiveAlarmHolder

    private var pendingTab by mutableStateOf<ClockTab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch(Dispatchers.IO) {
            alarmRepository.rescheduleEnabledAlarms()
        }
        processIntent(intent)

        setContent {
            val prefs by preferences.settings.collectAsStateWithLifecycle(
                initialValue = ClockPreferencesData(),
            )
            val activeAlarmId by activeAlarmHolder.activeAlarmId.collectAsStateWithLifecycle()

            LaunchedEffect(activeAlarmId) {
                if (activeAlarmId != null) {
                    val ringingIntent = Intent(this@MainActivity, AlarmRingingActivity::class.java).apply {
                        putExtra(AlarmScheduler.EXTRA_ALARM_ID, activeAlarmId)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    startActivity(ringingIntent)
                }
            }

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

@Composable
private fun ClockAppShell(
    pendingTab: ClockTab?,
    onConsumePendingTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    var selectedTab by rememberSaveable { mutableStateOf(ClockTab.CLOCK) }
    val currentOnConsume by rememberUpdatedState(onConsumePendingTab)

    LaunchedEffect(pendingTab) {
        if (pendingTab != null) {
            selectedTab = pendingTab
            navController.popBackStack(ROUTE_MAIN, inclusive = false)
            currentOnConsume()
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        NavHost(
            navController = navController,
            startDestination = ROUTE_MAIN,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it / PARALLAX_DIVISOR }) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it / PARALLAX_DIVISOR }) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) },
        ) {
            composable(ROUTE_MAIN) {
                BackHandler(enabled = selectedTab != ClockTab.CLOCK) {
                    selectedTab = ClockTab.CLOCK
                }
                MainTabsScaffold(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    onOpenSettings = {
                        navController.navigate(ClockTab.SETTINGS_ROUTE) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(ClockTab.SETTINGS_ROUTE) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    SettingsScreen(onNavigateBack = { navController.popBackStack() })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainTabsScaffold(
    selectedTab: ClockTab,
    onSelectTab: (ClockTab) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text(text = stringResource(selectedTab.labelRes)) },
                    actions = {
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.settings),
                            )
                        }
                    },
                )
            },
            bottomBar = {
                NavigationBar {
                    ClockTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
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
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Crossfade(targetState = selectedTab, label = "tabCrossfade") { tab ->
                    when (tab) {
                        ClockTab.CLOCK -> ClockScreen(
                            onOpenAlarms = { onSelectTab(ClockTab.ALARM) },
                        )
                        ClockTab.ALARM -> AlarmScreen()
                        ClockTab.TIMER -> TimerScreen()
                        ClockTab.STOPWATCH -> StopwatchScreen()
                    }
                }
            }
        }
    }
}
