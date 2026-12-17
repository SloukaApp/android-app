package com.slouka.app.ui.screens.account.timezone.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.account.AccountRepository
import com.slouka.app.ui.accountErrorState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.TimeZone
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class TimezoneViewModel @Inject constructor(private val repository: AccountRepository) : ViewModel() {
    private val zones = (TimeZone.getAvailableIDs().filter { '/' in it && !it.startsWith("SystemV/") } + "UTC")
        .sorted()
    private val mState = MutableStateFlow(
        TimezoneViewState(deviceTimezone = TimeZone.getDefault().id.takeIf { it in zones }, timezones = zones)
    )
    val state = this.mState.asStateFlow()

    init {
        this.load()
    }

    fun onEvent(event: TimezoneViewEvent) {
        when (event) {
            is TimezoneViewEvent.QueryChanged -> {
                val query = event.query.trim()
                this.mState.update {
                    it.copy(
                        query = event.query,
                        timezones = this.zones.filter { zone -> zone.replace('_', ' ').contains(query, ignoreCase = true) }
                    )
                }
            }
            is TimezoneViewEvent.Selected -> this.mState.update {
                if (it.isSaving || it.saved || event.timezone !in this.zones) it
                else it.copy(selection = event.timezone, error = it.error?.takeIf { error -> error.isWaiting })
            }
            TimezoneViewEvent.Retry -> if (this.state.value.error?.isWaiting != true && this.state.value.savedTimezone == null &&
                !this.state.value.isLoading
            ) this.load()
            TimezoneViewEvent.Save -> this.save()
        }
    }

    private fun load() {
        this.mState.update { it.copy(isLoading = true, error = null) }
        this.viewModelScope.launch {
            repository.getTimezone().fold(
                onSuccess = { timezone ->
                    mState.update { it.copy(savedTimezone = timezone, selection = timezone, isLoading = false) }
                },
                onFailure = { failure ->
                    mState.update { it.copy(isLoading = false, error = failure.accountErrorState(R.string.timezone_load_error)) }
                }
            )
        }
    }

    private fun save() {
        val current = this.state.value
        val timezone = current.selection ?: return
        if (!current.canSave || current.error?.isWaiting == true) return
        this.mState.update { it.copy(isSaving = true, error = null) }
        this.viewModelScope.launch {
            repository.updateTimezone(timezone).fold(
                onSuccess = { updated ->
                    mState.update { it.copy(savedTimezone = updated, selection = updated, isSaving = false, saved = true) }
                },
                onFailure = { failure ->
                    mState.update { it.copy(isSaving = false, error = failure.accountErrorState(R.string.timezone_save_error)) }
                }
            )
        }
    }
}
