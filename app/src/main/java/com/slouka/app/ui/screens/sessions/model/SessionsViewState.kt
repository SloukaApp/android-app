package com.slouka.app.ui.screens.sessions.model

import com.slouka.app.account.session.AccountSession
import com.slouka.app.ui.errors.ErrorViewState

data class SessionsViewState(
    val sessions: List<AccountSession> = emptyList(),
    val terminatingIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val loadError: ErrorViewState? = null,
    val isSignOutAllConfirmationOpen: Boolean = false,
    val isSigningOutAll: Boolean = false
) {
    val canSignOutAll: Boolean
        get() = !isSignOutAllConfirmationOpen && !isSigningOutAll && terminatingIds.isEmpty()
}
