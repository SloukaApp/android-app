package com.slouka.app.ui.screens.account.timezone.model

import com.slouka.app.ui.errors.ErrorViewState

internal data class TimezoneViewState(
    val savedTimezone: String? = null,
    val selection: String? = null,
    val deviceTimezone: String? = null,
    val query: String = "",
    val timezones: List<String> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: ErrorViewState? = null
) {
    val canSave: Boolean
        get() = this.savedTimezone != null && this.selection != null &&
            this.selection != this.savedTimezone && !this.isSaving && !this.saved
}
