package com.slouka.app.account.validation

import android.util.Patterns
import com.slouka.app.R
import javax.inject.Inject

class AuthFormValidator @Inject constructor() {
    fun validateLogin(email: String, password: String): Map<FormField, Int> = buildMap {
        validateEmail(email)
        if (password.isBlank()) put(FormField.PASSWORD, R.string.auth_error_password_required)
    }

    fun validateRegistration(
        email: String,
        password: String,
        passwordConfirmation: String,
        isConsentActive: Boolean
    ): Map<FormField, Int> = buildMap {
        validateEmail(email)
        validateNewPassword(password, passwordConfirmation)
        if (!isConsentActive) put(FormField.CONSENT, R.string.register_error_consent_required)
    }

    fun validatePasswordChange(
        currentPassword: String,
        newPassword: String,
        passwordConfirmation: String
    ): Map<FormField, Int> = buildMap {
        if (currentPassword.isBlank()) put(FormField.CURRENT_PASSWORD, R.string.auth_error_password_required)
        validateNewPassword(newPassword, passwordConfirmation)
    }

    private fun MutableMap<FormField, Int>.validateEmail(email: String) {
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            put(FormField.EMAIL, R.string.auth_error_invalid_email)
        }
    }

    private fun MutableMap<FormField, Int>.validateNewPassword(password: String, passwordConfirmation: String) {
        if (password.isBlank()) {
            put(FormField.PASSWORD, R.string.auth_error_password_required)
        } else if (password.codePointCount(0, password.length) < 8) {
            put(FormField.PASSWORD, R.string.auth_error_password_length)
        }
        if (password != passwordConfirmation) {
            put(FormField.CONFIRMATION, R.string.auth_error_password_mismatch)
        } else if (passwordConfirmation.isBlank()) {
            put(FormField.CONFIRMATION, R.string.auth_error_confirmation_required)
        }
    }
}
