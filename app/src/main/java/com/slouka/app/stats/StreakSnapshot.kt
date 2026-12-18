package com.slouka.app.stats

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.time.Instant

internal data class StreakSnapshot(val days: Int, val activeToday: Boolean, val today: String, val timezone: String) {
    fun isCurrentDay(at: Instant): Boolean = this.today == SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
        timeZone = TimeZone.getTimeZone(this@StreakSnapshot.timezone)
    }.format(at.toEpochMilliseconds())

    fun isExtensionOf(previous: StreakSnapshot, acceptedAt: Instant?): Boolean {
        if (!this.activeToday || this.days <= previous.days || this.timezone != previous.timezone ||
            (acceptedAt != null && !this.isCurrentDay(acceptedAt))
        ) return false

        if (this.today == previous.today) return !previous.activeToday
        if (!previous.activeToday) return false

        // A recovered session reports the grade without its acceptance time.
        val yesterday = ActivityMonth.fromDate(this.today).calendar().apply {
            set(Calendar.DAY_OF_MONTH, this@StreakSnapshot.today.takeLast(2).toInt() - 1)
        }
        return previous.today == SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
            timeZone = yesterday.timeZone
        }.format(yesterday.time)
    }
}
