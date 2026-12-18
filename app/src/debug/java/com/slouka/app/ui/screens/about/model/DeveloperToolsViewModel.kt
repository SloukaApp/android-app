package com.slouka.app.ui.screens.about.model

import androidx.lifecycle.ViewModel
import com.slouka.app.R
import com.slouka.app.network.errors.NetworkError
import com.slouka.app.network.errors.NetworkFailure
import com.slouka.app.notifications.TestNotification
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.ui.errors.toErrorState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
internal class DeveloperToolsViewModel @Inject constructor(
    private val notification: TestNotification
) : ViewModel() {
    private val mError = MutableStateFlow<ErrorViewState?>(null)
    private val mMessage = MutableStateFlow<Int?>(null)
    val error = this.mError.asStateFlow()
    val message = this.mMessage.asStateFlow()

    fun simulateFailure() {
        val next = when (this.error.value?.reason) {
            NetworkError.CONNECTION -> NetworkError.TIMEOUT
            NetworkError.TIMEOUT -> NetworkError.SERVER
            NetworkError.SERVER -> null
            else -> NetworkError.CONNECTION
        }
        this.mError.value = next?.let { NetworkFailure(it).toErrorState(R.string.debug_error) }
    }

    fun sendTestNotification() {
        this.mMessage.value = if (this.notification.show()) R.string.debug_reminder_sent else R.string.debug_reminder_blocked
    }
}
