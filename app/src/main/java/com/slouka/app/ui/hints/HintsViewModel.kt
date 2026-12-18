package com.slouka.app.ui.hints

import androidx.lifecycle.ViewModel
import com.slouka.app.settings.HintsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
internal class HintsViewModel @Inject constructor(private val repository: HintsRepository) : ViewModel() {
    private val mState = MutableStateFlow(HintsViewState(repository.enabled, repository.seen))
    val state = this.mState.asStateFlow()

    fun show(hint: FeatureHint): Boolean {
        val current = this.state.value
        val next = current.offer(hint)
        if (next == current) return false
        this.update(next)
        return true
    }

    fun discover(hint: FeatureHint) {
        this.update(this.state.value.discover(hint))
    }

    fun dismiss(hint: FeatureHint) {
        val current = this.state.value
        if (current.active == hint) this.mState.value = current.copy(active = null)
    }

    fun setEnabled(enabled: Boolean) {
        this.repository.enabled = enabled
        this.mState.value = this.state.value.copy(enabled = enabled, active = null)
    }

    fun reset() {
        this.update(HintsViewState(enabled = this.state.value.enabled))
    }

    private fun update(next: HintsViewState) {
        if (next.seen != this.state.value.seen) this.repository.seen = next.seen
        this.mState.value = next
    }
}
