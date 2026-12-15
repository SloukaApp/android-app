package com.slouka.app.stats

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.time.Instant

internal data class StreakSnapshot(val days: Int, val activeToday: Boolean, val today: String, val timezone: String) {
    fun isCurrentDay(at: Instant): Boolean = this.today == this.dateOf(at)

    fun isExtensionOf(previous: StreakSnapshot, acceptedAt: Instant): Boolean {
        if (!this.activeToday || this.days <= previous.days || this.timezone != previous.timezone ||
            !this.isCurrentDay(acceptedAt)
        ) return false

        return if (this.today == previous.today) !previous.activeToday
        else previous.activeToday && previous.today == this.dateOf(acceptedAt, dayOffset = -1)
    }

    private fun dateOf(at: Instant, dayOffset: Int = 0): String {
        val zone = TimeZone.getTimeZone(this.timezone)
        val calendar = Calendar.getInstance(zone, Locale.ROOT).apply {
            timeInMillis = at.toEpochMilliseconds()
            add(Calendar.DAY_OF_MONTH, dayOffset)
        }
        return SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = zone }.format(calendar.time)
    }
}
