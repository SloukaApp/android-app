package com.slouka.app.ui.screens.about.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.diagnostics.DiagnosticsRepository
import com.slouka.app.diagnostics.DiagnosticsSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
internal class AboutViewModel @Inject constructor(
    private val repository: DiagnosticsRepository
) : ViewModel() {
    private val mState = MutableStateFlow(AboutViewState())
    private val mSnapshot = MutableStateFlow<DiagnosticsSnapshot?>(null)
    val state = this.mState.asStateFlow()
    val snapshot = this.mSnapshot.asStateFlow()
    private var timeout: Job? = null
    private var loading: Job? = null

    fun tapLogo() {
        this.timeout?.cancel()
        val next = this.state.value.tap()
        this.mState.value = next
        if (next.diagnosticsOpen) {
            this.refresh()
        } else {
            this.timeout = this.viewModelScope.launch {
                delay(2000L)
                mState.value = AboutViewState()
            }
        }
    }

    fun refresh() {
        if (!this.state.value.diagnosticsOpen || this.loading?.isActive == true) return
        this.loading = this.viewModelScope.launch { mSnapshot.value = repository.snapshot() }
    }

    fun closeDiagnostics() {
        this.loading?.cancel()
        this.mState.value = AboutViewState()
    }
}
