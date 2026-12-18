package com.slouka.app.ui.screens.account.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.account.AccountRepository
import com.slouka.app.ui.accountErrorState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AccountViewModel @Inject constructor(private val repository: AccountRepository) : ViewModel() {
    private val mState = MutableStateFlow(AccountViewState())
    internal val state = this.mState.asStateFlow()
    val accountEmail = this.repository.accountEmail

    fun toggleDetails() {
        this.mState.update { it.copy(expanded = !it.expanded) }
        if (this.state.value.expanded && this.state.value.error == null) this.loadDetails()
    }

    fun loadDetails() {
        val current = this.state.value
        if (current.isLoading || current.details != null || current.error?.isWaiting == true) return
        this.mState.update { it.copy(isLoading = true, error = null) }
        this.viewModelScope.launch {
            repository.getAccountDetails().fold(
                onSuccess = { details -> mState.update { it.copy(details = details, isLoading = false) } },
                onFailure = { failure ->
                    val error = failure.accountErrorState(R.string.account_details_error)
                    mState.update { it.copy(isLoading = false, error = error) }
                }
            )
        }
    }
}
