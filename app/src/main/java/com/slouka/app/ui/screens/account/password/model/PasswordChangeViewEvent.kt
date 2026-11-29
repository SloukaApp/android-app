package com.slouka.app.ui.screens.account.password.model

internal sealed interface PasswordChangeViewEvent {
    data class CurrentPasswordChanged(val value: String) : PasswordChangeViewEvent
    data class NewPasswordChanged(val value: String) : PasswordChangeViewEvent
    data class PasswordConfirmationChanged(val value: String) : PasswordChangeViewEvent
    data class NewPasswordAutofilled(val value: String) : PasswordChangeViewEvent
    data object SubmitClicked : PasswordChangeViewEvent
    data object SuccessAnimationFinished : PasswordChangeViewEvent
}
