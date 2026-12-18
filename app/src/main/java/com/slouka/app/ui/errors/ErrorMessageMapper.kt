package com.slouka.app.ui.errors

import android.os.SystemClock
import androidx.annotation.StringRes
import com.slouka.app.R
import com.slouka.app.network.errors.NetworkError
import com.slouka.app.network.errors.NetworkFailure
import com.slouka.app.network.errors.networkFailure
import com.slouka.app.ui.UiText

internal fun Throwable.errorState(@StringRes title: Int): ErrorViewState = this.networkFailure().toErrorState(title)

internal fun NetworkFailure.toErrorState(@StringRes title: Int): ErrorViewState {
    val description = when (this.error) {
        NetworkError.CONNECTION -> R.string.network_connection
        NetworkError.TIMEOUT -> R.string.network_timeout
        NetworkError.UNAUTHORIZED -> R.string.auth_error_sign_in_again
        NetworkError.FORBIDDEN -> R.string.network_forbidden
        NetworkError.NOT_FOUND -> R.string.network_not_found
        NetworkError.CONFLICT -> R.string.network_conflict
        NetworkError.INVALID_INPUT -> R.string.network_invalid_input
        NetworkError.RATE_LIMIT -> R.string.auth_error_rate_limit
        NetworkError.SERVER -> R.string.network_server
        NetworkError.UNKNOWN -> null
    }
    return ErrorViewState(
        title = UiText.Resource(title),
        description = description?.let { UiText.Resource(it) },
        reason = this.error,
        retryAtMillis = this.retryAfterSeconds?.let { SystemClock.elapsedRealtime() + it * 1_000L }
    )
}
