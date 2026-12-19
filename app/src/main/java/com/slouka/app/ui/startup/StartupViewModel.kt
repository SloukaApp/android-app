package com.slouka.app.ui.startup

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.account.session.SessionManager
import com.slouka.app.account.session.SessionResetReason
import com.slouka.app.settings.AppSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.ProviderException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PendingSharedDeck = "pending_shared_deck"
private const val PendingPractice = "pending_practice"

@HiltViewModel
class StartupViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    settingsRepository: AppSettingsRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {
    private val mState = MutableStateFlow(StartupState.CHECKING)
    val state = mState.asStateFlow()
    val settings = settingsRepository.settings
    val pendingSharedDeck = this.savedState.getStateFlow<String?>(PendingSharedDeck, null)
    val pendingPractice = this.savedState.getStateFlow(PendingPractice, false)
    var allowHome by mutableStateOf(false)
        private set
    var animateLogout by mutableStateOf(false)
        private set
    var passwordChangePending by mutableStateOf(false)
        private set
    var passwordChanged by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val sessionResets = sessionManager.sessionResets
            val initialReset = sessionResets.value
            val hasSession = withContext(Dispatchers.IO) { hasReadableSession() }
            allowHome = hasSession && sessionResets.value == initialReset
            mState.value = if (allowHome) {
                StartupState.SIGNED_IN
            } else StartupState.SIGNED_OUT

            sessionResets.dropWhile { it == initialReset }.collect {
                onPracticeOpened()
                passwordChangePending = it.reason == SessionResetReason.PASSWORD_CHANGE_PENDING
                if (!passwordChangePending) {
                    animateLogout = it.reason == SessionResetReason.LOGOUT
                    passwordChanged = it.reason == SessionResetReason.PASSWORD_CHANGED
                    allowHome = false
                }
            }
        }
    }

    fun onHomeOpened() {
        animateLogout = false
        passwordChangePending = false
        passwordChanged = false
        allowHome = true
    }

    fun onPracticeReminder() {
        this.savedState[PendingPractice] = true
    }

    fun onPracticeOpened() {
        this.savedState[PendingPractice] = false
    }

    fun onSharedDeckLink(deckId: String) {
        this.savedState[PendingSharedDeck] = deckId
    }

    fun onSharedDeckOpened(deckId: String) {
        if (this.pendingSharedDeck.value == deckId) this.savedState[PendingSharedDeck] = null
    }

    fun onSharedDeckSignInRequired(deckId: String) {
        if (this.pendingSharedDeck.value == null) this.onSharedDeckLink(deckId)
    }

    private fun hasReadableSession(): Boolean = try {
        sessionManager.hasStoredSession()
    } catch (failure: GeneralSecurityException) {
        unreadableSession()
    } catch (failure: IOException) {
        unreadableSession()
    } catch (failure: ProviderException) {
        unreadableSession()
    } catch (failure: IllegalArgumentException) {
        unreadableSession()
    } catch (failure: ClassCastException) {
        unreadableSession()
    }

    private fun unreadableSession(): Boolean {
        Log.w("StartupViewModel", "Could not read the saved session")
        return false
    }
}
