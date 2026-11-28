package com.slouka.app.ui.screens.account.password.model

import com.slouka.app.ui.UiText

internal sealed interface PasswordChangeViewEffect {
    data class ShowError(val message: UiText) : PasswordChangeViewEffect
}
