package com.hdg.clock.ui.timer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.hdg.clock.R
import com.hdg.clock.data.local.TimerEntity
import com.hdg.clock.data.local.TimerStatus
import com.hdg.clock.domain.TimeFormatters

private const val PRESET_1_MIN = 1
private const val PRESET_3_MIN = 3
private const val PRESET_5_MIN = 5
private const val PRESET_10_MIN = 10
private const val PRESET_15_MIN = 15
private const val PRESET_30_MIN = 30

private val PRESET_MINUTES = listOf(
    PRESET_1_MIN,
    PRESET_3_MIN,
    PRESET_5_MIN,
    PRESET_10_MIN,
    PRESET_15_MIN,
    PRESET_30_MIN,
)
private const val MILLIS_PER_MINUTE = 60_000L

@Composable
fun TimerScreen(
    modifier: Modifier = Modifier,
    viewModel: TimerViewModel = hiltViewModel(),
) {
    val timers by viewModel.timers.collectAsStateWithLifecycle()
    var showAddSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "presets") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = PRESET_MINUTES, key = { it }) { minutes ->
                        AssistChip(
                            onClick = { viewModel.createTimer(minutes * MILLIS_PER_MINUTE) },
                            label = { Text(text = stringResource(R.string.preset_minutes, minutes)) },
                        )
                    }
                }
            }

            if (timers.isEmpty()) {
                item(key = "empty") {
                    EmptyTimersCard()
                }
            } else {
                items(items = timers, key = { it.id }) { timer ->
                    TimerCard(
                        timer = timer,
                        onStartOrResume = { viewModel.startOrResume(timer.id) },
                        onPause = { viewModel.pause(timer.id) },
                        onAddMinute = { viewModel.addOneMinute(timer.id) },
                        onReset = { viewModel.reset(timer.id) },
                        onDelete = { viewModel.deleteTimer(timer.id) },
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddSheet = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.add_timer),
            )
        }
    }

    if (showAddSheet) {
        AddTimerSheet(
            onStartTimer = { durationMillis, label, vibrate ->
                viewModel.createTimer(durationMillis, label, vibrate)
                showAddSheet = false
            },
            onDismiss = { showAddSheet = false },
        )
    }
}

@Composable
private fun EmptyTimersCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.HourglassEmpty,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.no_timers),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.no_timers_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TimerCard(
    timer: TimerEntity,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onAddMinute: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFinished = timer.state == TimerStatus.FINISHED.name
    val isRunning = timer.state == TimerStatus.RUNNING.name
    val rawProgress = if (timer.durationMillis > 0L) {
        (timer.remainingMillis.toFloat() / timer.durationMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(targetValue = rawProgress, label = "timerProgress")
    val cardColor = if (isFinished) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = cardColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = timer.label.ifBlank { stringResource(R.string.timer_default_label) },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isFinished) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.delete),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .size(164.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 8.dp,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                Text(
                    text = if (isFinished) {
                        stringResource(R.string.timer_finished)
                    } else {
                        TimeFormatters.formatTimerDuration(timer.remainingMillis)
                    },
                    style = if (isFinished) {
                        MaterialTheme.typography.titleLarge
                    } else {
                        MaterialTheme.typography.headlineLarge
                    },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                if (isFinished) {
                    FilledTonalButton(onClick = onAddMinute) {
                        Text(text = stringResource(R.string.add_one_minute))
                    }
                    Button(
                        onClick = onReset,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Text(text = stringResource(R.string.dismiss))
                    }
                } else {
                    FilledTonalButton(onClick = onReset) {
                        Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                    }
                    Button(onClick = if (isRunning) onPause else onStartOrResume) {
                        Icon(
                            imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text(
                            text = stringResource(
                                when {
                                    isRunning -> R.string.pause
                                    timer.state == TimerStatus.PAUSED.name -> R.string.resume
                                    else -> R.string.start
                                },
                            ),
                        )
                    }
                    FilledTonalButton(onClick = onAddMinute) {
                        Text(text = stringResource(R.string.add_one_minute))
                    }
                }
            }
        }
    }
}
