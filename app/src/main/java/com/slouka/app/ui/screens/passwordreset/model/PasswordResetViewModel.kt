package com.slouka.app.ui.screens.passwordreset.model

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.account.AccountRepository
import com.slouka.app.account.exceptions.AccountRequestException
import com.slouka.app.account.validation.AuthFormValidator
import com.slouka.app.account.validation.FormField
import com.slouka.app.ui.UiText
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
internal class PasswordResetViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val validator: AuthFormValidator
) : ViewModel() {
    private val mViewState = MutableStateFlow(PasswordResetViewState())
    private val mViewEffect = Channel<PasswordResetViewEffect>(Channel.BUFFERED)
    private var emailInitialized = false

    val state = this.mViewState.asStateFlow()
    val effect = this.mViewEffect.receiveAsFlow()

    fun initializeEmail(email: String) {
        if (this.emailInitialized) return
        this.emailInitialized = true
        this.mViewState.update { it.copy(email = email) }
    }

    fun onEvent(event: PasswordResetViewEvent) {
        when (event) {
            is PasswordResetViewEvent.EmailChanged -> this.edit(PasswordResetPhase.EMAIL, FormField.EMAIL) {
                it.copy(email = event.value)
            }
            is PasswordResetViewEvent.CodeChanged -> this.edit(PasswordResetPhase.CODE, FormField.CODE) {
                it.copy(code = event.value)
            }
            is PasswordResetViewEvent.NewPasswordChanged -> this.edit(
                PasswordResetPhase.CODE, FormField.PASSWORD, FormField.CONFIRMATION
            ) { it.copy(newPassword = event.value) }
            is PasswordResetViewEvent.PasswordConfirmationChanged -> this.edit(
                PasswordResetPhase.CODE, FormField.CONFIRMATION
            ) { it.copy(passwordConfirmation = event.value) }
            is PasswordResetViewEvent.NewPasswordAutofilled -> this.edit(
                PasswordResetPhase.CODE, FormField.PASSWORD, FormField.CONFIRMATION
            ) { it.copy(newPassword = event.value, passwordConfirmation = event.value) }
            PasswordResetViewEvent.RequestCode -> this.sendCode(resend = false)
            PasswordResetViewEvent.ResendCode -> this.sendCode(resend = true)
            PasswordResetViewEvent.ConfirmReset -> this.confirmReset()
            PasswordResetViewEvent.ChangeEmail -> this.mViewState.update {
                if (it.phase == PasswordResetPhase.CODE) PasswordResetViewState(email = it.email) else it
            }
            PasswordResetViewEvent.CodeRequestAnimationFinished -> this.mViewState.update {
                if (it.phase == PasswordResetPhase.CODE_READY) it.copy(phase = PasswordResetPhase.CODE) else it
            }
        }
    }

    private fun edit(
        phase: PasswordResetPhase,
        vararg fields: FormField,
        update: (PasswordResetViewState) -> PasswordResetViewState
    ) {
        this.mViewState.update { state ->
            if (state.phase != phase) state
            else update(state).copy(fieldErrors = state.fieldErrors - fields.toSet())
        }
    }

    private fun sendCode(resend: Boolean) {
        val current = this.state.value
        val editing = if (resend) PasswordResetPhase.CODE else PasswordResetPhase.EMAIL
        if (current.phase != editing) return

        this.validator.validateEmail(current.email)?.let { error ->
            this.showFieldErrors(editing, mapOf(FormField.EMAIL to error))
            return
        }

        val loading = if (resend) PasswordResetPhase.RESENDING_CODE else PasswordResetPhase.REQUESTING_CODE
        this.mViewState.update { it.copy(phase = loading, fieldErrors = emptyMap()) }
        this.viewModelScope.launch {
            accountRepository.requestPasswordReset(current.email).fold(
                onSuccess = {
                    mViewState.update {
                        if (resend) it.copy(phase = editing, code = "", codeRevision = it.codeRevision + 1)
                        else it.copy(email = it.email.trim(), phase = PasswordResetPhase.CODE_READY)
                    }
                },
                onFailure = { showRequestError(editing, it, R.string.password_reset_error_send) }
            )
        }
    }

    private fun confirmReset() {
        val current = this.state.value
        if (current.phase != PasswordResetPhase.CODE) return

        val errors = this.validator.validatePasswordReset(current.code, current.newPassword, current.passwordConfirmation)
        if (errors.isNotEmpty()) {
            this.showFieldErrors(PasswordResetPhase.CODE, errors)
            return
        }

        this.mViewState.update { it.copy(phase = PasswordResetPhase.RESETTING, fieldErrors = emptyMap()) }
        this.viewModelScope.launch {
            accountRepository.resetPassword(current.email, current.code, current.newPassword).fold(
                onSuccess = { mViewState.update { it.copy(phase = PasswordResetPhase.RESET, code = "") } },
                onFailure = { failure ->
                    if ((failure as? AccountRequestException)?.statusCode == HTTP_UNAUTHORIZED) {
                        showFieldErrors(PasswordResetPhase.CODE, mapOf(FormField.CODE to R.string.password_reset_error_code))
                    } else {
                        showRequestError(PasswordResetPhase.CODE, failure, R.string.password_reset_error_confirm)
                    }
                }
            )
        }
    }

    private fun showFieldErrors(phase: PasswordResetPhase, errors: Map<FormField, Int>) {
        this.mViewState.update {
            it.copy(
                phase = phase,
                fieldErrors = errors,
                shakenFields = errors.keys,
                invalidAttempt = it.invalidAttempt + 1
            )
        }
    }

    private suspend fun showRequestError(phase: PasswordResetPhase, failure: Throwable, @StringRes fallback: Int) {
        this.mViewState.update { it.copy(phase = phase) }
        val message = if ((failure as? AccountRequestException)?.statusCode == 429) {
            R.string.password_reset_error_rate_limit
        } else fallback
        this.mViewEffect.send(PasswordResetViewEffect.ShowError(UiText.Resource(message)))
    }
}
