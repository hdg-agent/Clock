package com.hdg.clock.ui.clock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.preferences.ClockPreferencesData
import com.hdg.clock.data.repository.AlarmRepository
import com.hdg.clock.data.repository.WorldClockRepository
import com.hdg.clock.domain.WorldCity
import com.hdg.clock.domain.WorldClockCatalog
import com.hdg.clock.system.AlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject

private const val CLOCK_TICK_MS = 500L
private const val STOP_TIMEOUT_MS = 5000L

data class WorldClockItem(
    val zoneId: String,
    val cityName: String,
    val zonedTime: ZonedDateTime,
    val offsetLabel: String,
    val dayDelta: Int,
)

data class ClockUiState(
    val now: ZonedDateTime,
    val use24HourFormat: Boolean? = null,
    val showSeconds: Boolean = false,
    val nextAlarmMillis: Long? = null,
    val worldClocks: List<WorldClockItem> = emptyList(),
    val searchQuery: String = "",
    val availableCities: List<WorldCity> = WorldClockCatalog.cities,
)

@HiltViewModel
class ClockViewModel @Inject constructor(
    private val worldClockRepository: WorldClockRepository,
    alarmRepository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler,
    preferences: ClockPreferences,
    private val clock: Clock,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")

    private val tickerFlow = flow {
        while (true) {
            emit(clock.instant())
            delay(CLOCK_TICK_MS)
        }
    }

    val uiState: StateFlow<ClockUiState> = combine(
        tickerFlow,
        preferences.settings,
        worldClockRepository.observeWorldClocks(),
        alarmRepository.observeAlarms(),
        searchQuery,
    ) { instant, prefs, clocks, alarms, query ->
        buildUiState(instant, prefs, clocks, alarms.isNotEmpty(), query)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = ClockUiState(now = ZonedDateTime.now(clock)),
    )

    private fun buildUiState(
        instant: Instant,
        prefs: ClockPreferencesData,
        clocks: List<com.hdg.clock.data.local.WorldClockEntity>,
        @Suppress("UNUSED_PARAMETER") hasAlarms: Boolean,
        query: String,
    ): ClockUiState {
        val localZone = clock.zone
        val now = ZonedDateTime.ofInstant(instant, localZone)
        val addedZones = clocks.map { it.zoneId }.toSet()
        val worldItems = clocks.mapNotNull { entity ->
            val zone = runCatching { ZoneId.of(entity.zoneId) }.getOrNull() ?: return@mapNotNull null
            WorldClockItem(
                zoneId = entity.zoneId,
                cityName = entity.cityName,
                zonedTime = ZonedDateTime.ofInstant(instant, zone),
                offsetLabel = WorldClockCatalog.formatOffsetDifference(zone, localZone, instant),
                dayDelta = WorldClockCatalog.relativeDayDelta(zone, localZone, instant),
            )
        }
        val filteredCities = WorldClockCatalog.search(query)
            .filterNot { it.zoneId in addedZones }

        return ClockUiState(
            now = now,
            use24HourFormat = prefs.use24HourFormat,
            showSeconds = prefs.showSeconds,
            nextAlarmMillis = alarmScheduler.nextScheduledAlarmTimeMillis(),
            worldClocks = worldItems,
            searchQuery = query,
            availableCities = filteredCities,
        )
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun addCity(city: WorldCity) {
        viewModelScope.launch {
            worldClockRepository.addCity(city)
            searchQuery.value = ""
        }
    }

    fun removeCity(zoneId: String) {
        viewModelScope.launch {
            worldClockRepository.removeCity(zoneId)
        }
    }

    companion object {
        val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
    }
}
