package com.slouka.app.stats

import com.slouka.app.stats.local.StatsEntity
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsEntityTest {
    @Test
    fun cacheExpiresAtMidnightInAccountTimezone() {
        val saved = Instant.parse("2026-12-31T20:59:00Z")
        val stats = StatsEntity("account", 3, true, "2026-12-31", "Europe/Minsk", saved.toEpochMilliseconds())
        assertTrue(stats.isFresh(saved))
        assertFalse(stats.isFresh(saved + 1.minutes))
    }

    @Test
    fun cacheExpiresAfterThirtyMinutesOrAClockRollback() {
        val saved = Instant.parse("2026-12-31T12:00:00Z")
        val stats = StatsEntity("account", 3, true, "2026-12-31", "UTC", saved.toEpochMilliseconds())
        assertFalse(stats.isFresh(saved - 1.minutes))
        assertTrue(stats.isFresh(saved + 29.minutes))
        assertFalse(stats.isFresh(saved + 30.minutes))
    }
}
