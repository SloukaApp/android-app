package com.slouka.app.ui.screens.sessions.model

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.account.AccountRepository
import com.slouka.app.account.exceptions.AccountRequestException
import com.slouka.app.ui.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SessionsViewModel @Inject constructor(
    private val accountRepository: AccountRepository
) : ViewModel() {
    private val mViewState = MutableStateFlow(SessionsViewState())
    private val mViewEffect = Channel<SessionsViewEffect>(Channel.BUFFERED)

    val state = this.mViewState.asStateFlow()
    val effect = this.mViewEffect.receiveAsFlow()

    init {
        this.loadSessions()
    }

    fun onEvent(event: SessionsViewEvent) {
        when (event) {
            SessionsViewEvent.RetryLoading -> if (this.state.value.loadError != null) this.loadSessions()
            is SessionsViewEvent.TerminateSession -> this.terminateSession(event.id)
            SessionsViewEvent.SignOutAllClicked -> this.mViewState.update {
                if (it.canSignOutAll) it.copy(isSignOutAllConfirmationOpen = true) else it
            }
            SessionsViewEvent.SignOutAllDismissed -> this.mViewState.update {
                it.copy(isSignOutAllConfirmationOpen = false)
            }
            SessionsViewEvent.SignOutAllConfirmed -> this.signOutAll()
        }
    }

    private fun loadSessions() {
        this.mViewState.update { it.copy(isLoading = true, loadError = null) }
        this.viewModelScope.launch {
            accountRepository.listSessions().fold(
                onSuccess = { sessions ->
                    mViewState.update { it.copy(sessions = sessions, isLoading = false) }
                },
                onFailure = { failure ->
                    val message = errorMessage(failure, R.string.sessions_error_load)
                    mViewState.update { it.copy(isLoading = false, loadError = message) }
                }
            )
        }
    }

    private fun terminateSession(id: String) {
        val current = this.state.value
        val session = current.sessions.find { it.id == id } ?: return
        if (current.isSigningOutAll || current.isSignOutAllConfirmationOpen) return
        if (session.isCurrent || id in current.terminatingIds) return

        this.mViewState.update { it.copy(terminatingIds = it.terminatingIds + id) }
        this.viewModelScope.launch {
            try {
                accountRepository.revokeSession(id).fold(
                    onSuccess = {
                        mViewState.update { it.copy(sessions = it.sessions.filterNot { session -> session.id == id }) }
                    },
                    onFailure = { failure ->
                        mViewEffect.send(SessionsViewEffect.ShowError(errorMessage(failure, R.string.sessions_error_end)))
                    }
                )
            } finally {
                mViewState.update { it.copy(terminatingIds = it.terminatingIds - id) }
            }
        }
    }

    private fun signOutAll() {
        val current = this.state.value
        if (!current.isSignOutAllConfirmationOpen || current.isSigningOutAll) return

        this.mViewState.value = current.copy(isSignOutAllConfirmationOpen = false, isSigningOutAll = true)
        this.viewModelScope.launch {
            accountRepository.logoutEverywhere().onFailure { failure ->
                val message = errorMessage(failure, R.string.sessions_error_sign_out_all)
                mViewState.update { it.copy(isSigningOutAll = false) }
                mViewEffect.send(SessionsViewEffect.ShowError(message))
            }
        }
    }

    private fun errorMessage(failure: Throwable, @StringRes fallback: Int): UiText =
        (failure as? AccountRequestException)?.detailMessage?.takeIf { it.isNotBlank() }?.let { UiText.Raw(it) }
            ?: UiText.Resource(fallback)
}
