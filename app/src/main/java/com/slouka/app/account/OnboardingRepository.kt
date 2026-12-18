package com.slouka.app.account

import android.content.Context
import androidx.core.content.edit
import com.slouka.app.account.session.AccountDataRequests
import com.slouka.app.network.api.AccountApi
import com.slouka.app.settings.AppSettingsPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.filterNotNull

@Singleton
internal class OnboardingRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val api: AccountApi,
    private val requests: AccountDataRequests
) {
    private val store = AppSettingsPreferences.local(context)
    val accounts = this.requests.accountId.filterNotNull()

    private fun key(id: String) = "onboarding_$id"

    suspend fun shouldOffer(id: String): Boolean {
        when (this.store.getString(this.key(id), null)) {
            "completed" -> return false
            "pending" -> {
                this.sync(id)
                return false
            }
        }
        return this.requests.request { session, accountId ->
            check(accountId == id)
            val profile = this.api.getProfile(session)
            this.requests.checkSession(session)
            check(profile.id == id)
            if (profile.onboardingCompleted) this.markCompleted(id)
            !profile.onboardingCompleted
        }.getOrDefault(false)
    }

    suspend fun complete(id: String) {
        if (this.requests.accountId.value != id) return
        // Closing the tour also works offline. Retry the write on the next resume.
        this.store.edit { putString(key(id), "pending") }
        this.sync(id)
    }

    private suspend fun sync(id: String) {
        this.requests.request { session, accountId ->
            check(accountId == id)
            val profile = this.api.completeOnboarding(session)
            this.requests.checkSession(session)
            if (profile.id == id && profile.onboardingCompleted) this.markCompleted(id)
        }
    }

    private fun markCompleted(id: String) {
        this.store.edit { putString(key(id), "completed") }
    }
}
