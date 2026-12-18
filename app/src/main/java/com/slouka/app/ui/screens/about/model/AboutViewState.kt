package com.slouka.app.ui.screens.about.model

internal data class AboutViewState(
    val taps: Int = 0,
    val diagnosticsOpen: Boolean = false
) {
    fun tap(): AboutViewState = when {
        this.diagnosticsOpen -> this
        this.taps == 6 -> AboutViewState(diagnosticsOpen = true)
        else -> this.copy(taps = this.taps + 1)
    }
}
