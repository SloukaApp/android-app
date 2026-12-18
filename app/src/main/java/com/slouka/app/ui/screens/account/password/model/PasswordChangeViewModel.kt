package com.slouka.app.ui.screens.account.password.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.account.AccountRepository
import com.slouka.app.account.exceptions.AccountRequestException
import com.slouka.app.account.validation.AuthFormValidator
import com.slouka.app.account.validation.FormField
import com.slouka.app.ui.accountErrorMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class PasswordChangeViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val validator: AuthFormValidator
) : ViewModel() {
    private val mViewState = MutableStateFlow(PasswordChangeViewState())
    private val mViewEffect = Channel<PasswordChangeViewEffect>(Channel.BUFFERED)
    private var pendingSignOut: (() -> Unit)? = null

    val state = this.mViewState.asStateFlow()
    val effect = this.mViewEffect.receiveAsFlow()

    fun onEvent(event: PasswordChangeViewEvent) {
        when (event) {
            is PasswordChangeViewEvent.CurrentPasswordChanged -> this.edit(FormField.CURRENT_PASSWORD) {
                val updated = it.copy(currentPassword = event.value)
                if (it.newPasswordAutofilled && it.newPassword == event.value) {
                    updated.copy(newPassword = "", passwordConfirmation = "", newPasswordAutofilled = false)
                } else updated
            }
            is PasswordChangeViewEvent.NewPasswordChanged -> this.edit(FormField.PASSWORD, FormField.CONFIRMATION) {
                it.copy(newPassword = event.value, newPasswordAutofilled = false)
            }
            is PasswordChangeViewEvent.PasswordConfirmationChanged -> this.edit(FormField.CONFIRMATION) {
                it.copy(passwordConfirmation = event.value, newPasswordAutofilled = false)
            }
            is PasswordChangeViewEvent.NewPasswordAutofilled -> this.autofillNewPassword(event.value)
            PasswordChangeViewEvent.SubmitClicked -> this.changePassword()
            PasswordChangeViewEvent.SuccessAnimationFinished -> {
                if (this.state.value.phase == PasswordChangePhase.ACCEPTED) {
                    this.mViewState.value = PasswordChangeViewState(phase = PasswordChangePhase.ACCEPTED)
                    this.finishSignOut()
                }
            }
        }
    }

    private fun autofillNewPassword(value: String) {
        if (value.isEmpty() || value == this.state.value.currentPassword) return

        this.edit(FormField.PASSWORD, FormField.CONFIRMATION) {
            it.copy(newPassword = value, passwordConfirmation = value, newPasswordAutofilled = true)
        }
    }

    private fun edit(vararg fields: FormField, update: (PasswordChangeViewState) -> PasswordChangeViewState) {
        this.mViewState.update { state ->
            if (state.phase != PasswordChangePhase.EDITING) state
            else update(state).copy(fieldErrors = state.fieldErrors - fields.toSet())
        }
    }

    private fun changePassword() {
        val current = this.state.value
        if (current.phase != PasswordChangePhase.EDITING) return

        val errors = this.validator.validatePasswordChange(
            current.currentPassword, current.newPassword, current.passwordConfirmation
        )
        if (errors.isNotEmpty()) {
            this.showFieldErrors(errors)
            return
        }

        this.mViewState.update { it.copy(phase = PasswordChangePhase.REQUESTING, fieldErrors = emptyMap()) }
        this.viewModelScope.launch {
            accountRepository.changePassword(current.currentPassword, current.newPassword).fold(
                onSuccess = { finishSignOut ->
                    this@PasswordChangeViewModel.pendingSignOut = finishSignOut
                    mViewState.update { it.copy(phase = PasswordChangePhase.ACCEPTED) }
                },
                onFailure = { showRequestError(it) }
            )
        }
    }

    private fun showFieldErrors(errors: Map<FormField, Int>) {
        this.mViewState.update {
            it.copy(
                phase = PasswordChangePhase.EDITING,
                fieldErrors = errors,
                shakenFields = errors.keys,
                invalidAttempt = it.invalidAttempt + 1
            )
        }
    }

    private suspend fun showRequestError(failure: Throwable) {
        val response = failure as? AccountRequestException
        if (response?.statusCode == HTTP_UNAUTHORIZED && response.detailMessage == "Invalid credentials") {
            this.showFieldErrors(mapOf(FormField.CURRENT_PASSWORD to R.string.password_change_error_current))
            return
        }

        this.mViewState.update { it.copy(phase = PasswordChangePhase.EDITING) }
        this.mViewEffect.send(PasswordChangeViewEffect.ShowError(failure.accountErrorMessage(R.string.password_change_error_request)))
    }

    private fun finishSignOut() {
        val signOut = this.pendingSignOut
        this.pendingSignOut = null
        signOut?.invoke()
    }

    override fun onCleared() {
        this.finishSignOut()
        super.onCleared()
    }
}
