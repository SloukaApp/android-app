package com.slouka.app.notifications

import com.slouka.app.network.api.requests.UpdateReminderTimeRequest
import com.slouka.app.network.api.responses.AccountProfileResponse
import java.time.Instant
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSettingsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun changingTimeDoesNotChangeTheServerSwitchOrTimezone() {
        val request = UpdateReminderTimeRequest(ReminderSettings.apiTime(7 * 60 + 5))
        assertEquals("""{"reminder_time":"07:05:00"}""", Json.encodeToString(request))
        val profile = this.json.decodeFromString<AccountProfileResponse>(
            """{"id":"account","reminders_enabled":true,"reminder_time":"07:05:00.000","timezone":"Europe/Minsk"}"""
        )
        assertEquals(425, ReminderSettings.parseTime(profile.reminderTime))
        assertEquals(false, ReminderSettings().enabled)
    }

    @Test
    fun absentTimeUsesEveningAndMidnightIsSupported() {
        assertEquals(19 * 60, ReminderSettings.parseTime(null))
        assertEquals(0, ReminderSettings.parseTime("00:00:00"))
        assertEquals(1439, ReminderSettings.parseTime("23:59"))
    }

    @Test
    fun nextOccurrenceUsesTheAccountDay() {
        val settings = ReminderSettings(timezone = "Europe/Minsk")
        val target = Instant.parse("2026-12-17T16:00:00Z").toEpochMilli()
        assertEquals(target, settings.nextAt(target - 1))
        assertEquals(target + 86_400_000L, settings.nextAt(target))
        assertEquals("2026-12-18", settings.dateAt(Instant.parse("2026-12-17T21:00:00Z").toEpochMilli()))
    }

    @Test
    fun lateWorkDoesNotDuplicateOrCrossMidnight() {
        val settings = ReminderSettings(enabled = true, timezone = "Europe/Minsk")
        val evening = Instant.parse("2026-12-17T20:45:00Z").toEpochMilli()
        val midnight = Instant.parse("2026-12-17T21:00:00Z").toEpochMilli()
        val day = settings.dateAt(evening)
        assertTrue(settings.canDeliver(evening, evening, null, false))
        assertFalse(settings.canDeliver(evening, evening, day, false))
        assertTrue(settings.canDeliver(evening, evening, day, true))
        assertFalse(settings.canDeliver(evening, midnight, day, true))
        assertFalse(settings.canDeliver(evening, midnight, null, false))
        assertFalse(settings.copy(enabled = false).canDeliver(evening, evening, null, false))
    }

    @Test
    fun localTimeStaysTheSameAcrossClockChanges() {
        val settings = ReminderSettings(timezone = "Europe/Berlin")
        for ((from, to) in listOf(
            "2026-03-28T18:00:00Z" to "2026-03-29T17:00:00Z",
            "2026-10-24T17:00:00Z" to "2026-10-25T18:00:00Z"
        )) {
            assertEquals(Instant.parse(to).toEpochMilli(), settings.nextAt(Instant.parse(from).toEpochMilli()))
        }
    }
}
