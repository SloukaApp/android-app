package com.slouka.app.ui.screens.sessions.model

import com.slouka.app.account.session.AccountSession
import com.slouka.app.ui.errors.ErrorViewState

data class SessionsViewState(
    val sessions: List<AccountSession> = emptyList(),
    val expandedId: String? = null,
    val terminatingIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val loadError: ErrorViewState? = null,
    val isSignOutAllConfirmationOpen: Boolean = false,
    val isSigningOutAll: Boolean = false
) {
    fun toggleDetails(id: String): SessionsViewState {
        if (!this.canSignOutAll || this.sessions.none { it.id == id }) return this
        return this.copy(expandedId = id.takeUnless { it == this.expandedId })
    }

    fun withoutSession(id: String) = this.copy(
        sessions = this.sessions.filterNot { it.id == id },
        expandedId = this.expandedId?.takeUnless { it == id }
    )

    val canSignOutAll: Boolean
        get() = !isSignOutAllConfirmationOpen && !isSigningOutAll && terminatingIds.isEmpty()
}
