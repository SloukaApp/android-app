package com.slouka.app.ui.screens.account.timezone.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.account.AccountRepository
import com.slouka.app.settings.AppSettingsRepository
import com.slouka.app.ui.accountErrorState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.TimeZone
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
internal class TimezoneViewModel @Inject constructor(
    private val repository: AccountRepository,
    private val settings: AppSettingsRepository
) : ViewModel() {
    private val mState = MutableStateFlow(TimezoneViewState(sort = TimezoneSort.fromKey(settings.timezoneSortKey)))
    val state = this.mState.asStateFlow()

    init {
        this.load()
    }

    fun onEvent(event: TimezoneViewEvent) {
        when (event) {
            is TimezoneViewEvent.QueryChanged -> this.mState.update { it.copy(query = event.query) }
            is TimezoneViewEvent.SortChanged -> {
                this.settings.rememberTimezoneSort(event.sort.key)
                this.mState.update { it.withSort(event.sort) }
            }
            is TimezoneViewEvent.Selected -> this.mState.update {
                if (it.isSaving || it.saved || it.timezones.none { zone -> zone.id == event.timezone }) it
                else it.copy(selection = event.timezone, error = it.error?.takeIf { error -> error.isWaiting })
            }
            TimezoneViewEvent.Retry -> if (this.state.value.error?.isWaiting != true && this.state.value.savedTimezone == null &&
                !this.state.value.isLoading
            ) this.load()
            TimezoneViewEvent.Save -> this.save()
            TimezoneViewEvent.SaveAcknowledged -> this.mState.update { it.copy(saved = false) }
        }
    }

    private fun load() {
        this.mState.update { it.copy(isLoading = true, error = null) }
        this.viewModelScope.launch {
            repository.getTimezone().fold(
                onSuccess = { timezone ->
                    val zones = withContext(Dispatchers.Default) {
                        TimezoneOption.available(TimeZone.getDefault().id, System.currentTimeMillis(), mState.value.sort)
                    }
                    mState.update {
                        it.copy(savedTimezone = timezone, selection = timezone, timezones = zones, isLoading = false)
                    }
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
