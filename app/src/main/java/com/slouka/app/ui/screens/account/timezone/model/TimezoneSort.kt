package com.slouka.app.ui.screens.account.timezone.model

internal enum class TimezoneSort(val key: String) {
    UTC_OFFSET("utc_offset"),
    NAME("name");

    val comparator: Comparator<TimezoneOption>
        get() = compareBy<TimezoneOption> { !it.isDevice }
            .thenBy { if (this == UTC_OFFSET) it.offsetMinutes else 0 }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }

    companion object {
        fun fromKey(key: String?): TimezoneSort = entries.firstOrNull { it.key == key } ?: UTC_OFFSET
    }
}
