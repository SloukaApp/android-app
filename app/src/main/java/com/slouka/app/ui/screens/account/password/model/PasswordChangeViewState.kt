package com.slouka.app.ui.screens.account.password.model

import com.slouka.app.account.validation.FormField

internal data class PasswordChangeViewState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val passwordConfirmation: String = "",
    val newPasswordAutofilled: Boolean = false,
    val phase: PasswordChangePhase = PasswordChangePhase.EDITING,
    val fieldErrors: Map<FormField, Int> = emptyMap(),
    val shakenFields: Set<FormField> = emptySet(),
    val invalidAttempt: Int = 0
)
