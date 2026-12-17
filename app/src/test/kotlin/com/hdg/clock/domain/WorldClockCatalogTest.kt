package com.hdg.clock.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class WorldClockCatalogTest {

    @Test
    fun `search with blank query returns full catalog`() {
        assertEquals(WorldClockCatalog.cities, WorldClockCatalog.search("   "))
    }

    @Test
    fun `search matches city, country, and zone id case insensitively`() {
        val byCity = WorldClockCatalog.search("tokyo")
        assertTrue(byCity.any { it.zoneId == "Asia/Tokyo" })

        val byCountry = WorldClockCatalog.search("france")
        assertTrue(byCountry.any { it.zoneId == "Europe/Paris" })

        val byZone = WorldClockCatalog.search("America/Sao_Paulo")
        assertEquals(1, byZone.size)
        assertEquals("São Paulo", byZone.first().cityName)

        assertTrue(WorldClockCatalog.search("AtlantisNonExistent").isEmpty())
    }

    @Test
    fun `formatOffsetDifference handles zero, whole, negative, and fractional offsets`() {
        val utc = ZoneId.of("UTC")
        val fixedInstant = Instant.parse("2026-01-15T12:00:00Z")

        assertEquals("0h", WorldClockCatalog.formatOffsetDifference(utc, utc, fixedInstant))
        assertEquals(
            "+9h",
            WorldClockCatalog.formatOffsetDifference(ZoneId.of("Asia/Tokyo"), utc, fixedInstant),
        )
        assertEquals(
            "-5h",
            WorldClockCatalog.formatOffsetDifference(ZoneId.of("America/New_York"), utc, fixedInstant),
        )
        assertEquals(
            "+5h30",
            WorldClockCatalog.formatOffsetDifference(ZoneId.of("Asia/Kolkata"), utc, fixedInstant),
        )
        assertEquals(
            "+5h45",
            WorldClockCatalog.formatOffsetDifference(ZoneId.of("Asia/Kathmandu"), utc, fixedInstant),
        )
    }

    @Test
    fun `relativeDayDelta detects same, next, and previous day`() {
        val utc = ZoneId.of("UTC")
        val lateUtc = Instant.parse("2026-01-15T22:00:00Z")
        assertEquals(0, WorldClockCatalog.relativeDayDelta(utc, utc, lateUtc))
        assertEquals(1, WorldClockCatalog.relativeDayDelta(ZoneId.of("Asia/Tokyo"), utc, lateUtc))

        val earlyUtc = Instant.parse("2026-01-15T01:00:00Z")
        assertEquals(-1, WorldClockCatalog.relativeDayDelta(ZoneId.of("America/New_York"), utc, earlyUtc))
    }
}
