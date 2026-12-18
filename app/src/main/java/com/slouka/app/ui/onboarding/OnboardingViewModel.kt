package com.slouka.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.account.OnboardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
internal class OnboardingViewModel @Inject constructor(
    private val repository: OnboardingRepository
) : ViewModel() {
    private val mState = MutableStateFlow(OnboardingViewState())
    val state = this.mState.asStateFlow()
    private var accountId: String? = null
    private var sync: Job? = null
    private var dismissed = false

    fun onResume() {
        if (this.sync?.isActive == true || this.state.value.step != null) return
        this.sync = this.viewModelScope.launch {
            val id = repository.accounts.first()
            accountId = id
            if (repository.shouldOffer(id) && !dismissed && state.value.step == null) {
                mState.value = state.value.copy(step = OnboardingStep.WELCOME)
            }
        }
    }

    fun onEvent(event: OnboardingViewEvent) {
        val current = this.state.value
        val next = current.reduce(event)
        this.mState.value = next
        if (current.step != null && next.step == null) {
            this.dismissed = true
            val id = this.accountId ?: return
            if (!current.replay) {
                this.sync = this.viewModelScope.launch { repository.complete(id) }
            }
        }
    }
}
