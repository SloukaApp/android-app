package com.slouka.app.ui

import androidx.annotation.StringRes
import com.slouka.app.R
import com.slouka.app.account.exceptions.AccountRequestException
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.ui.errors.errorState

internal fun Throwable.accountErrorMessage(@StringRes fallback: Int): UiText {
    val error = this.accountErrorState(fallback)
    return error.description ?: error.title
}

internal fun Throwable.accountErrorState(@StringRes fallback: Int): ErrorViewState {
    val message = when ((this as? AccountRequestException)?.detailMessage) {
        "Invalid credentials" -> R.string.login_error_invalid_credentials
        "Invalid or missing access token" -> R.string.auth_error_sign_in_again
        "Authorization conflict; retry the operation" -> R.string.auth_error_retry
        "Active device limit reached" -> R.string.login_error_device_limit
        "Email confirmation required" -> R.string.login_error_email_unconfirmed
        "Email already registered" -> R.string.register_error_email_taken
        "Invalid email confirmation" -> R.string.verification_error_invalid_code
        "Confirmation cannot be resent yet or email is already confirmed" -> R.string.verification_error_resend_unavailable
        "Confirmation saved but email could not be queued; request a new confirmation after the cooldown" ->
            R.string.verification_error_email_delivery
        "Device not found" -> R.string.sessions_error_not_found
        else -> return this.errorState(fallback)
    }
    return this.errorState(message).copy(description = null)
}
