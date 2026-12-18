package com.slouka.app.ui.screens.settings.model

import com.slouka.app.notifications.ReminderSettings
import com.slouka.app.ui.errors.ErrorViewState

internal data class ReminderViewState(
    val settings: ReminderSettings? = null,
    val allowed: Boolean = false,
    val saving: Boolean = false,
    val error: ErrorViewState? = null
)
