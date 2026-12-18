package com.slouka.app.ui.screens.account.timezone.model

import com.slouka.app.ui.errors.ErrorViewState

internal data class TimezoneViewState(
    val savedTimezone: String? = null,
    val selection: String? = null,
    val query: String = "",
    val sort: TimezoneSort = TimezoneSort.UTC_OFFSET,
    val timezones: List<TimezoneOption> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: ErrorViewState? = null
) {
    val selectedTimezone = this.timezones.firstOrNull { it.id == this.selection }
    val visibleTimezones = this.query.trim().replace('_', ' ').let { query ->
        if (query.isEmpty()) this.timezones else this.timezones.filter { it.matches(query) }
    }
    val timezoneGroups = this.visibleTimezones.groupBy { zone ->
        if (zone.isDevice) null else when (this.sort) {
            TimezoneSort.UTC_OFFSET -> zone.utcOffset
            TimezoneSort.NAME -> zone.name.first().uppercase()
        }
    }

    val hasChanges: Boolean
        get() = this.savedTimezone != null && this.selection != null && this.selection != this.savedTimezone

    val canSave: Boolean
        get() = this.hasChanges && !this.isSaving && !this.saved

    fun withSort(sort: TimezoneSort): TimezoneViewState =
        if (sort == this.sort) this else this.copy(sort = sort, timezones = this.timezones.sortedWith(sort.comparator))
}
