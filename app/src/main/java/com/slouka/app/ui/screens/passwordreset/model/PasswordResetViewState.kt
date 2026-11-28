package com.slouka.app.ui.screens.passwordreset.model

import com.slouka.app.account.validation.FormField

internal data class PasswordResetViewState(
    val email: String = "",
    val code: String = "",
    val newPassword: String = "",
    val passwordConfirmation: String = "",
    val phase: PasswordResetPhase = PasswordResetPhase.EMAIL,
    val fieldErrors: Map<FormField, Int> = emptyMap(),
    val shakenFields: Set<FormField> = emptySet(),
    val invalidAttempt: Int = 0,
    val codeRevision: Int = 0
) {
    val isLoading: Boolean
        get() = phase == PasswordResetPhase.REQUESTING_CODE ||
            phase == PasswordResetPhase.RESENDING_CODE ||
            phase == PasswordResetPhase.RESETTING
}
