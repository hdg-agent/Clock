package com.hdg.clock.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hdg.clock.BuildConfig
import com.hdg.clock.R
import com.hdg.clock.data.preferences.ThemeMode

private const val SNOOZE_5_MIN = 5
private const val SNOOZE_10_MIN = 10
private const val SNOOZE_15_MIN = 15
private const val SNOOZE_20_MIN = 20
private const val SNOOZE_30_MIN = 30
private const val TIMEOUT_1_MIN_SECS = 60
private const val TIMEOUT_2_MIN_SECS = 120
private const val TIMEOUT_5_MIN_SECS = 300
private const val TIMEOUT_10_MIN_SECS = 600
private const val TIMEOUT_15_MIN_SECS = 900

private val SNOOZE_OPTIONS_MINUTES = listOf(
    SNOOZE_5_MIN,
    SNOOZE_10_MIN,
    SNOOZE_15_MIN,
    SNOOZE_20_MIN,
    SNOOZE_30_MIN,
)
private val ALARM_TIMEOUT_OPTIONS_SECONDS = listOf(
    TIMEOUT_1_MIN_SECS,
    TIMEOUT_5_MIN_SECS,
    TIMEOUT_10_MIN_SECS,
    TIMEOUT_15_MIN_SECS,
)
private val TIMER_TIMEOUT_OPTIONS_SECONDS = listOf(
    TIMEOUT_1_MIN_SECS,
    TIMEOUT_2_MIN_SECS,
    TIMEOUT_5_MIN_SECS,
)
private const val SECONDS_PER_MINUTE = 60

private enum class SettingsDialog {
    THEME,
    TIME_FORMAT,
    SNOOZE,
    ALARM_TIMEOUT,
    TIMER_TIMEOUT,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var activeDialog by remember { mutableStateOf<SettingsDialog?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "appearance_header") {
                SectionHeader(title = stringResource(R.string.section_appearance))
            }
            item(key = "appearance_card") {
                SettingsCard {
                    ClickableSettingRow(
                        title = stringResource(R.string.theme_mode),
                        subtitle = themeLabel(settings.themeMode),
                        onClick = { activeDialog = SettingsDialog.THEME },
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        )
                        SwitchSettingRow(
                            title = stringResource(R.string.dynamic_colors),
                            checked = settings.useDynamicColor,
                            onCheckedChange = viewModel::setUseDynamicColor,
                        )
                    }
                }
            }

            item(key = "clock_header") {
                SectionHeader(title = stringResource(R.string.section_clock))
            }
            item(key = "clock_card") {
                SettingsCard {
                    SwitchSettingRow(
                        title = stringResource(R.string.show_seconds),
                        checked = settings.showSeconds,
                        onCheckedChange = viewModel::setShowSeconds,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )
                    ClickableSettingRow(
                        title = stringResource(R.string.time_format),
                        subtitle = when (settings.use24HourFormat) {
                            null -> stringResource(R.string.time_format_system)
                            true -> stringResource(R.string.time_format_24h)
                            false -> stringResource(R.string.time_format_12h)
                        },
                        onClick = { activeDialog = SettingsDialog.TIME_FORMAT },
                    )
                }
            }

            item(key = "alarms_header") {
                SectionHeader(title = stringResource(R.string.section_alarms))
            }
            item(key = "alarms_card") {
                SettingsCard {
                    ClickableSettingRow(
                        title = stringResource(R.string.snooze_duration),
                        subtitle = stringResource(R.string.minutes_value, settings.snoozeDurationMinutes),
                        onClick = { activeDialog = SettingsDialog.SNOOZE },
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )
                    ClickableSettingRow(
                        title = stringResource(R.string.auto_silence),
                        subtitle = stringResource(
                            R.string.minutes_value,
                            settings.alarmTimeoutSeconds / SECONDS_PER_MINUTE,
                        ),
                        onClick = { activeDialog = SettingsDialog.ALARM_TIMEOUT },
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )
                    SwitchSettingRow(
                        title = stringResource(R.string.gradual_volume),
                        checked = settings.gradualVolumeIncrease,
                        onCheckedChange = viewModel::setGradualVolumeIncrease,
                    )
                }
            }

            item(key = "timers_header") {
                SectionHeader(title = stringResource(R.string.section_timers))
            }
            item(key = "timers_card") {
                SettingsCard {
                    ClickableSettingRow(
                        title = stringResource(R.string.auto_silence),
                        subtitle = stringResource(
                            R.string.minutes_value,
                            settings.timerTimeoutSeconds / SECONDS_PER_MINUTE,
                        ),
                        onClick = { activeDialog = SettingsDialog.TIMER_TIMEOUT },
                    )
                }
            }

            item(key = "about_header") {
                SectionHeader(title = stringResource(R.string.section_about))
            }
            item(key = "about_card") {
                SettingsCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.app_launcher_name),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.version_label, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    when (activeDialog) {
        SettingsDialog.THEME -> OptionPickerDialog(
            title = stringResource(R.string.theme_mode),
            options = ThemeMode.entries,
            selected = settings.themeMode,
            labelFor = { themeLabel(it) },
            onSelect = {
                viewModel.setThemeMode(it)
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )

        SettingsDialog.TIME_FORMAT -> OptionPickerDialog(
            title = stringResource(R.string.time_format),
            options = listOf(null, true, false),
            selected = settings.use24HourFormat,
            labelFor = {
                when (it) {
                    null -> stringResource(R.string.time_format_system)
                    true -> stringResource(R.string.time_format_24h)
                    false -> stringResource(R.string.time_format_12h)
                }
            },
            onSelect = {
                viewModel.setUse24HourFormat(it)
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )

        SettingsDialog.SNOOZE -> OptionPickerDialog(
            title = stringResource(R.string.snooze_duration),
            options = SNOOZE_OPTIONS_MINUTES,
            selected = settings.snoozeDurationMinutes,
            labelFor = { stringResource(R.string.minutes_value, it) },
            onSelect = {
                viewModel.setSnoozeDurationMinutes(it)
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )

        SettingsDialog.ALARM_TIMEOUT -> OptionPickerDialog(
            title = stringResource(R.string.auto_silence),
            options = ALARM_TIMEOUT_OPTIONS_SECONDS,
            selected = settings.alarmTimeoutSeconds,
            labelFor = { stringResource(R.string.minutes_value, it / SECONDS_PER_MINUTE) },
            onSelect = {
                viewModel.setAlarmTimeoutSeconds(it)
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )

        SettingsDialog.TIMER_TIMEOUT -> OptionPickerDialog(
            title = stringResource(R.string.auto_silence),
            options = TIMER_TIMEOUT_OPTIONS_SECONDS,
            selected = settings.timerTimeoutSeconds,
            labelFor = { stringResource(R.string.minutes_value, it / SECONDS_PER_MINUTE) },
            onSelect = {
                viewModel.setTimerTimeoutSeconds(it)
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )

        null -> Unit
    }
}

@Composable
private fun themeLabel(mode: ThemeMode): String {
    return when (mode) {
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
        ThemeMode.AMOLED -> stringResource(R.string.theme_amoled)
    }
}

@Composable
private fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun ClickableSettingRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelFor: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column {
                options.forEach { option ->
                    Surface(
                        onClick = { onSelect(option) },
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(
                                selected = option == selected,
                                onClick = { onSelect(option) },
                            )
                            Text(
                                text = labelFor(option),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}
