package com.hdg.clock.ui.stopwatch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hdg.clock.R
import com.hdg.clock.data.repository.StopwatchLap
import com.hdg.clock.data.repository.StopwatchStatus
import com.hdg.clock.domain.TimeFormatters

@Composable
fun StopwatchScreen(
    modifier: Modifier = Modifier,
    viewModel: StopwatchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isRunning = state.status == StopwatchStatus.RUNNING
    val isIdle = state.status == StopwatchStatus.IDLE

    val fastestLapNumber = rememberExtremeLapNumber(state.laps, fastest = true)
    val slowestLapNumber = rememberExtremeLapNumber(state.laps, fastest = false)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = TimeFormatters.formatStopwatch(state.elapsedMillis),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (state.laps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = TimeFormatters.formatStopwatch(state.currentLapMillis),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isIdle) {
                FilledTonalButton(
                    onClick = viewModel::reset,
                    modifier = Modifier.height(52.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.reset),
                    )
                }
            }

            Button(
                onClick = viewModel::startOrPause,
                modifier = Modifier.height(56.dp),
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text(
                    text = stringResource(
                        when {
                            isRunning -> R.string.pause
                            state.status == StopwatchStatus.PAUSED -> R.string.resume
                            else -> R.string.start
                        },
                    ),
                )
            }

            if (!isIdle) {
                FilledTonalButton(
                    onClick = viewModel::lap,
                    enabled = isRunning,
                    modifier = Modifier.height(52.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = stringResource(R.string.lap),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (state.laps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.lap_header_number),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.6f),
                )
                Text(
                    text = stringResource(R.string.lap_header_lap),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.lap_header_total),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider()
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                items(items = state.laps, key = { it.number }) { lap ->
                    val color = when (lap.number) {
                        fastestLapNumber -> MaterialTheme.colorScheme.primary
                        slowestLapNumber -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.lap_number, lap.number),
                            style = MaterialTheme.typography.bodyLarge,
                            color = color,
                            modifier = Modifier.weight(0.6f),
                        )
                        Text(
                            text = TimeFormatters.formatStopwatch(lap.lapMillis),
                            style = MaterialTheme.typography.bodyLarge,
                            color = color,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = TimeFormatters.formatStopwatch(lap.totalMillis),
                            style = MaterialTheme.typography.bodyLarge,
                            color = color,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private fun rememberExtremeLapNumber(laps: List<StopwatchLap>, fastest: Boolean): Int? {
    if (laps.size < 2) return null
    val selected = if (fastest) {
        laps.minByOrNull { it.lapMillis }
    } else {
        laps.maxByOrNull { it.lapMillis }
    }
    return selected?.number
}
