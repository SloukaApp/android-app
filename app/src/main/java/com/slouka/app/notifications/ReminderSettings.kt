package com.slouka.app.notifications

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

internal data class ReminderSettings(
    val enabled: Boolean = false,
    val minutes: Int = DefaultMinutes,
    val timezone: String = "UTC"
) {
    fun dateAt(millis: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
        timeZone = TimeZone.getTimeZone(timezone)
    }.format(millis)

    fun nextAt(now: Long): Long {
        val next = Calendar.getInstance(TimeZone.getTimeZone(this.timezone), Locale.ROOT)
        next.timeInMillis = now
        if (next.get(Calendar.HOUR_OF_DAY) * 60 + next.get(Calendar.MINUTE) >= this.minutes) {
            next.add(Calendar.DAY_OF_MONTH, 1)
        }
        next.set(Calendar.HOUR_OF_DAY, this.minutes / 60)
        next.set(Calendar.MINUTE, this.minutes % 60)
        next.set(Calendar.SECOND, 0)
        next.set(Calendar.MILLISECOND, 0)
        return next.timeInMillis
    }

    fun canDeliver(target: Long, now: Long, lastDay: String?, snooze: Boolean): Boolean {
        if (!this.enabled || now < target) return false
        val day = this.dateAt(now)
        return this.dateAt(target) == day && (snooze || lastDay != day)
    }

    companion object {
        const val DefaultMinutes = 19 * 60

        fun parseTime(value: String?): Int {
            val parts = value?.split(':') ?: return DefaultMinutes
            val hour = parts.first().toIntOrNull()?.takeIf { it in 0..23 } ?: return DefaultMinutes
            val minute = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 0..59 } ?: return DefaultMinutes
            return hour * 60 + minute
        }

        fun apiTime(minutes: Int): String {
            require(minutes in 0 until 24 * 60)
            return String.format(Locale.ROOT, "%02d:%02d:00", minutes / 60, minutes % 60)
        }
    }
}
