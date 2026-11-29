package com.slouka.app.ui.screens.passwordreset.model

internal sealed interface PasswordResetViewEvent {
    data class EmailChanged(val value: String) : PasswordResetViewEvent
    data class CodeChanged(val value: String) : PasswordResetViewEvent
    data class NewPasswordChanged(val value: String) : PasswordResetViewEvent
    data class PasswordConfirmationChanged(val value: String) : PasswordResetViewEvent
    data class NewPasswordAutofilled(val value: String) : PasswordResetViewEvent
    data object RequestCode : PasswordResetViewEvent
    data object ResendCode : PasswordResetViewEvent
    data object ConfirmReset : PasswordResetViewEvent
    data object ChangeEmail : PasswordResetViewEvent
    data object CodeRequestAnimationFinished : PasswordResetViewEvent
}
