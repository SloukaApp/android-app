package com.slouka.app.ui.screens.settings.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.notifications.ReminderRepository
import com.slouka.app.settings.AppLanguage
import com.slouka.app.settings.AppSettingsRepository
import com.slouka.app.ui.accountErrorState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AppSettingsViewModel @Inject internal constructor(
    private val repository: AppSettingsRepository,
    private val reminders: ReminderRepository
) : ViewModel() {
    val settings = this.repository.settings
    private val mReminderState = MutableStateFlow(
        ReminderViewState(settings = reminders.localSettings(), allowed = reminders.canNotify())
    )
    internal val reminderState = this.mReminderState.asStateFlow()
    private var pendingMinutes: Int? = null

    init {
        this.syncReminder()
    }

    internal fun refreshPermission() {
        this.mReminderState.update { it.copy(allowed = this.reminders.canNotify()) }
    }

    internal fun setRemindersEnabled(enabled: Boolean) {
        val settings = this.reminders.setEnabled(enabled)
        this.mReminderState.update { it.copy(settings = settings, allowed = this.reminders.canNotify()) }
    }

    internal fun syncReminder(minutes: Int? = this.pendingMinutes) {
        if (this.mReminderState.value.saving || this.mReminderState.value.error?.isWaiting == true) return
        this.pendingMinutes = minutes
        this.mReminderState.update { it.copy(saving = true, error = null) }
        this.viewModelScope.launch {
            val result = reminders.sync(minutes)
            if (result.isSuccess) pendingMinutes = null
            val message = if (minutes == null) R.string.reminder_load_error else R.string.reminder_save_error
            val error = result.exceptionOrNull()?.accountErrorState(message)
            mReminderState.update {
                it.copy(settings = reminders.localSettings(), saving = false, error = error)
            }
        }
    }

    fun setAnimationsEnabled(enabled: Boolean) = this.repository.setAnimationsEnabled(enabled)

    fun setDynamicFlameEnabled(enabled: Boolean) = this.repository.setDynamicFlameEnabled(enabled)

    fun setAnimateFlameChanges(enabled: Boolean) = this.repository.setAnimateFlameChanges(enabled)

    fun setLanguage(language: AppLanguage) = this.repository.setLanguage(language)
}
