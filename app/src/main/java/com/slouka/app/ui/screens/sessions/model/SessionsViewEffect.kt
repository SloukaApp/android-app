package com.slouka.app.ui.screens.sessions.model

import com.slouka.app.ui.UiText

sealed interface SessionsViewEffect {
    data class ShowError(val message: UiText) : SessionsViewEffect
}
