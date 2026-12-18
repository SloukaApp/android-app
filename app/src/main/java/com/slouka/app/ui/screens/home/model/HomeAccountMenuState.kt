package com.slouka.app.ui.screens.home.model

import com.slouka.app.ui.errors.ErrorViewState

data class HomeAccountMenuState(
    val isOpen: Boolean = false,
    val logoutPhase: LogoutPhase = LogoutPhase.IDLE,
    val logoutError: ErrorViewState? = null,
    val destination: AccountMenuDestination? = null,
    val isLogoutConfirmationOpen: Boolean = false
) {
    val isLoggingOut: Boolean
        get() = logoutPhase != LogoutPhase.IDLE
}
