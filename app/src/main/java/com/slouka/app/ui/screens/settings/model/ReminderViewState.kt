package com.slouka.app.ui.screens.settings.model

import androidx.annotation.StringRes
import com.slouka.app.notifications.ReminderSettings

internal data class ReminderViewState(
    val settings: ReminderSettings? = null,
    val allowed: Boolean = false,
    val saving: Boolean = false,
    @StringRes val error: Int? = null
)
