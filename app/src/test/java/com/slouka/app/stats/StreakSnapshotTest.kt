package com.slouka.app.stats

import kotlin.time.Instant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakSnapshotTest {
    private val pending = StreakSnapshot(0, false, "2026-12-13", "Europe/Minsk")
    private val active = this.pending.copy(days = 1, activeToday = true)

    @Test
    fun celebratesFirstAnswerInServerTimezone() {
        val acceptedAt = Instant.parse("2026-12-12T21:01:00Z")
        assertTrue(this.active.isExtensionOf(this.pending, acceptedAt))
    }

    @Test
    fun ignoresEarlierAnswersAndRepeatedActivity() {
        assertFalse(this.active.isExtensionOf(this.pending, Instant.parse("2026-12-12T20:59:00Z")))
        assertFalse(this.active.isExtensionOf(this.active, Instant.parse("2026-12-13T09:00:00Z")))
    }

    @Test
    fun continuesStreakAcrossMidnightDuringPractice() {
        val yesterday = this.active.copy(today = "2026-12-12")
        val acceptedAt = Instant.parse("2026-12-12T21:01:00Z")
        assertTrue(this.active.copy(days = 2).isExtensionOf(yesterday, acceptedAt))
        assertFalse(this.active.copy(days = 2).isExtensionOf(yesterday.copy(timezone = "UTC"), acceptedAt))
    }
}
