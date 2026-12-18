package com.slouka.app.ui.screens.activity.model

import com.slouka.app.stats.ActivityCalendar
import com.slouka.app.stats.ActivityMonth
import com.slouka.app.stats.StatsSummary
import com.slouka.app.ui.errors.ErrorViewState

internal data class ActivityViewState(
    val summary: StatsSummary? = null,
    val month: ActivityMonth? = null,
    val calendar: ActivityCalendar? = null,
    val isLoading: Boolean = true,
    val error: ErrorViewState? = null
) {
    val latestMonth: ActivityMonth?
        get() = (this.calendar?.today ?: this.summary?.streak?.today)?.let(ActivityMonth::fromDate)

    fun forMonth(month: ActivityMonth): ActivityViewState = this.copy(
        month = month,
        calendar = null,
        isLoading = true,
        error = null
    )
}
