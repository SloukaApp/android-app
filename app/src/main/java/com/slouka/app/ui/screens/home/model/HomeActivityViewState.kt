package com.slouka.app.ui.screens.home.model

import com.slouka.app.stats.StatsSummary
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.ui.screens.activity.model.ActivityDayState

internal data class HomeActivityViewState(
    val summary: StatsSummary? = null,
    val week: List<ActivityDayState> = emptyList(),
    val error: ErrorViewState? = null
)
