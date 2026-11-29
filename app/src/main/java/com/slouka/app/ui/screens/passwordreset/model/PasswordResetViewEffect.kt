package com.slouka.app.ui.screens.passwordreset.model

import com.slouka.app.ui.UiText

internal sealed interface PasswordResetViewEffect {
    data class ShowError(val message: UiText) : PasswordResetViewEffect
}
