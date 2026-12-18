package com.slouka.app.ui.screens.account.timezone.model

import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

internal data class TimezoneOption(val id: String, val offsetMinutes: Int, val isDevice: Boolean = false) {
    val name = this.id.replace('_', ' ')
    val utcOffset = String.format(
        Locale.ROOT, "UTC%s%02d:%02d", if (this.offsetMinutes < 0) "-" else "+",
        abs(this.offsetMinutes) / 60, abs(this.offsetMinutes) % 60
    )

    fun matches(query: String): Boolean =
        this.name.contains(query, ignoreCase = true) || this.utcOffset.contains(query, ignoreCase = true)

    companion object {
        fun available(deviceId: String, atMillis: Long, sort: TimezoneSort): List<TimezoneOption> =
            TimeZone.getAvailableIDs().asSequence()
                .filter { it == deviceId || ('/' in it && !it.startsWith("SystemV/")) }
                .plus("UTC")
                .distinct()
                .map { id ->
                    val minutes = TimeZone.getTimeZone(id).getOffset(atMillis) / 60_000
                    TimezoneOption(id, minutes, isDevice = id == deviceId)
                }
                .sortedWith(sort.comparator)
                .toList()
    }
}
