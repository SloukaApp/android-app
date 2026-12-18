package com.slouka.app.ui.errors

import android.os.SystemClock
import com.slouka.app.network.errors.NetworkError
import com.slouka.app.ui.UiText

data class ErrorViewState(
    val title: UiText,
    val description: UiText? = null,
    val reason: NetworkError = NetworkError.UNKNOWN,
    val retryAtMillis: Long? = null
) {
    val isWaiting: Boolean
        get() = retryAtMillis != null && remainingSeconds() > 0

    fun remainingSeconds(now: Long = SystemClock.elapsedRealtime()): Int {
        val deadline = this.retryAtMillis ?: return 0
        return ((deadline - now).coerceAtLeast(0L) + 999L).div(1_000L).toInt()
    }
}
