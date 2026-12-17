package com.hdg.clock.domain

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

data class WorldCity(
    val zoneId: String,
    val cityName: String,
    val countryName: String,
)

object WorldClockCatalog {
    val cities: List<WorldCity> = listOf(
        WorldCity("Pacific/Honolulu", "Honolulu", "United States"),
        WorldCity("America/Anchorage", "Anchorage", "United States"),
        WorldCity("America/Los_Angeles", "Los Angeles", "United States"),
        WorldCity("America/Denver", "Denver", "United States"),
        WorldCity("America/Chicago", "Chicago", "United States"),
        WorldCity("America/Mexico_City", "Mexico City", "Mexico"),
        WorldCity("America/New_York", "New York", "United States"),
        WorldCity("America/Toronto", "Toronto", "Canada"),
        WorldCity("America/Bogota", "Bogotá", "Colombia"),
        WorldCity("America/Lima", "Lima", "Peru"),
        WorldCity("America/Santiago", "Santiago", "Chile"),
        WorldCity("America/Sao_Paulo", "São Paulo", "Brazil"),
        WorldCity("America/Argentina/Buenos_Aires", "Buenos Aires", "Argentina"),
        WorldCity("Atlantic/Reykjavik", "Reykjavík", "Iceland"),
        WorldCity("Europe/London", "London", "United Kingdom"),
        WorldCity("Europe/Dublin", "Dublin", "Ireland"),
        WorldCity("Europe/Lisbon", "Lisbon", "Portugal"),
        WorldCity("Africa/Casablanca", "Casablanca", "Morocco"),
        WorldCity("Europe/Paris", "Paris", "France"),
        WorldCity("Europe/Brussels", "Brussels", "Belgium"),
        WorldCity("Europe/Amsterdam", "Amsterdam", "Netherlands"),
        WorldCity("Europe/Berlin", "Berlin", "Germany"),
        WorldCity("Europe/Madrid", "Madrid", "Spain"),
        WorldCity("Europe/Rome", "Rome", "Italy"),
        WorldCity("Europe/Zurich", "Zurich", "Switzerland"),
        WorldCity("Europe/Stockholm", "Stockholm", "Sweden"),
        WorldCity("Europe/Warsaw", "Warsaw", "Poland"),
        WorldCity("Europe/Athens", "Athens", "Greece"),
        WorldCity("Africa/Cairo", "Cairo", "Egypt"),
        WorldCity("Africa/Johannesburg", "Johannesburg", "South Africa"),
        WorldCity("Europe/Istanbul", "Istanbul", "Turkey"),
        WorldCity("Asia/Jerusalem", "Jerusalem", "Israel"),
        WorldCity("Asia/Riyadh", "Riyadh", "Saudi Arabia"),
        WorldCity("Africa/Nairobi", "Nairobi", "Kenya"),
        WorldCity("Europe/Moscow", "Moscow", "Russia"),
        WorldCity("Asia/Dubai", "Dubai", "United Arab Emirates"),
        WorldCity("Asia/Tehran", "Tehran", "Iran"),
        WorldCity("Asia/Karachi", "Karachi", "Pakistan"),
        WorldCity("Asia/Kolkata", "New Delhi", "India"),
        WorldCity("Asia/Kathmandu", "Kathmandu", "Nepal"),
        WorldCity("Asia/Dhaka", "Dhaka", "Bangladesh"),
        WorldCity("Asia/Bangkok", "Bangkok", "Thailand"),
        WorldCity("Asia/Jakarta", "Jakarta", "Indonesia"),
        WorldCity("Asia/Singapore", "Singapore", "Singapore"),
        WorldCity("Asia/Shanghai", "Beijing", "China"),
        WorldCity("Asia/Hong_Kong", "Hong Kong", "China"),
        WorldCity("Asia/Taipei", "Taipei", "Taiwan"),
        WorldCity("Asia/Seoul", "Seoul", "South Korea"),
        WorldCity("Asia/Tokyo", "Tokyo", "Japan"),
        WorldCity("Australia/Adelaide", "Adelaide", "Australia"),
        WorldCity("Australia/Sydney", "Sydney", "Australia"),
        WorldCity("Pacific/Noumea", "Nouméa", "New Caledonia"),
        WorldCity("Pacific/Auckland", "Auckland", "New Zealand"),
    )

    fun search(query: String): List<WorldCity> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return cities
        return cities.filter { city ->
            city.cityName.contains(trimmed, ignoreCase = true) ||
                city.countryName.contains(trimmed, ignoreCase = true) ||
                city.zoneId.contains(trimmed, ignoreCase = true)
        }
    }

    fun formatOffsetDifference(
        targetZone: ZoneId,
        localZone: ZoneId = ZoneId.systemDefault(),
        instant: Instant = Instant.now(),
    ): String {
        val localOffset = localZone.rules.getOffset(instant).totalSeconds
        val targetOffset = targetZone.rules.getOffset(instant).totalSeconds
        val diffSeconds = targetOffset - localOffset
        if (diffSeconds == 0) return "0h"
        val sign = if (diffSeconds > 0) "+" else "-"
        val absMinutes = Duration.ofSeconds(kotlin.math.abs(diffSeconds.toLong())).toMinutes()
        val hours = absMinutes / MINUTES_PER_HOUR
        val minutes = absMinutes % MINUTES_PER_HOUR
        return if (minutes == 0L) {
            "$sign${hours}h"
        } else {
            "$sign${hours}h${String.format(Locale.US, "%02d", minutes)}"
        }
    }

    fun relativeDayDelta(
        targetZone: ZoneId,
        localZone: ZoneId = ZoneId.systemDefault(),
        instant: Instant = Instant.now(),
    ): Int {
        val localDate = ZonedDateTime.ofInstant(instant, localZone).toLocalDate()
        val targetDate = ZonedDateTime.ofInstant(instant, targetZone).toLocalDate()
        return targetDate.compareTo(localDate).coerceIn(-1, 1)
    }

    private const val MINUTES_PER_HOUR = 60L
}
