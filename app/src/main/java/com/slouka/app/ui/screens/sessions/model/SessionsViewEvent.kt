package com.slouka.app.ui.screens.sessions.model

sealed interface SessionsViewEvent {
    data class ToggleDetails(val id: String) : SessionsViewEvent
    data object RetryLoading : SessionsViewEvent
    data class TerminateSession(val id: String) : SessionsViewEvent
    data object SignOutAllClicked : SessionsViewEvent
    data object SignOutAllDismissed : SessionsViewEvent
    data object SignOutAllConfirmed : SessionsViewEvent
}
