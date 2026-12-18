package com.slouka.app.account

import com.slouka.app.BuildConfig
import com.slouka.app.account.exceptions.AccountRequestException
import com.slouka.app.account.session.AccountDataRequests
import com.slouka.app.account.session.AccountSession
import com.slouka.app.account.session.SessionManager
import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.AuthenticationDiagnostics
import com.slouka.app.network.api.AccountApi
import com.slouka.app.network.api.AuthenticationApi
import com.slouka.app.network.api.requests.LoginRequest
import com.slouka.app.network.api.requests.PasswordChangeRequest
import com.slouka.app.network.api.requests.PasswordResetConfirmRequest
import com.slouka.app.network.api.requests.PasswordResetRequest
import com.slouka.app.network.api.requests.RegisterRequest
import com.slouka.app.network.api.requests.ResendCodeRequest
import com.slouka.app.network.api.requests.UpdateTimezoneRequest
import com.slouka.app.network.api.requests.VerificationRequest
import com.slouka.app.network.api.responses.AccountProfileResponse
import com.slouka.app.network.api.responses.DeviceResponse
import com.slouka.app.network.api.responses.TokenResponse
import com.slouka.app.notifications.ReminderScheduler
import com.slouka.app.stats.local.StatsLocalDataSource
import java.io.IOException
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import retrofit2.HttpException

@Singleton
class AccountRepository @Inject internal constructor(
    private val api: AuthenticationApi,
    private val accountApi: AccountApi,
    private val sessionManager: SessionManager,
    private val requests: AccountDataRequests,
    private val stats: StatsLocalDataSource,
    private val reminders: ReminderScheduler
) {
    val accountEmail = this.sessionManager.accountEmail
    private val mTimezoneRevision = MutableStateFlow(0)
    internal val timezoneRevision = this.mTimezoneRevision.asStateFlow()

    private suspend fun readProfile(): AccountProfileResponse {
        val session = checkNotNull(this.sessionManager.getTokens())
        val profile = this.accountApi.getProfile(session)
        this.requests.checkSession(session)
        this.requests.accountId.value?.let { check(profile.id == it) }
        return profile
    }

    internal suspend fun getAccountDetails(): Result<AccountDetails> = this.request("read account details") {
        AccountDetails.from(this.readProfile())
    }

    internal suspend fun getTimezone(): Result<String> = this.request("read profile timezone") {
        this.readProfile().timezone ?: "UTC"
    }

    internal suspend fun updateTimezone(timezone: String): Result<String> = this.request("update profile timezone") {
        this.requests.request { session, accountId ->
            val profile = this.accountApi.updateTimezone(UpdateTimezoneRequest(timezone), session)
            check(profile.id == accountId)
            this.requests.save(session) {
                this.stats.dao.clear(accountId)
                this.reminders.update(profile)
                this.mTimezoneRevision.update { it + 1 }
            }
            profile.timezone ?: "UTC"
        }.getOrThrow()
    }

    suspend fun login(email: String, password: String): Result<Unit> = this.request("login") {
        val accountEmail = email.trim()
        val tokens = this.api.login(LoginRequest(email = accountEmail, password = password))
        this.saveTokens(tokens, accountEmail)
    }

    suspend fun register(
        email: String,
        password: String,
        isConsentActive: Boolean
    ): Result<Unit> = this.request("register") {
        this.api.register(
            RegisterRequest(email = email.trim(), password = password, isConsentActive = isConsentActive)
        )
    }

    suspend fun verifyRegistration(email: String, code: String): Result<Unit> = this.request("confirm email") {
        val accountEmail = email.trim()
        val tokens = this.api.verifyEmail(VerificationRequest(email = accountEmail, code = code))
        this.saveTokens(tokens, accountEmail)
    }

    suspend fun resendConfirmationCode(email: String, password: String): Result<Unit> = this.request("resend code") {
        this.api.resendConfirmationCode(ResendCodeRequest(email = email.trim(), password = password))
    }

    suspend fun requestPasswordReset(email: String): Result<Unit> = this.request("request password reset") {
        this.api.requestPasswordReset(PasswordResetRequest(email = email.trim()))
    }

    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<Unit> =
        this.request("confirm password reset") {
            this.api.confirmPasswordReset(PasswordResetConfirmRequest(email.trim(), code, newPassword))
        }

    suspend fun logout(): Result<Unit> = this.logout("logout", this.accountApi::logout)

    suspend fun logoutEverywhere(): Result<Unit> =
        this.logout("logout everywhere", this.accountApi::logoutEverywhere)

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<() -> Unit> =
        this.request("change password") {
            val session = checkNotNull(this.sessionManager.getTokens())
            this.accountApi.changePassword(PasswordChangeRequest(currentPassword, newPassword), session)
            this.sessionManager.clearAfterPasswordChange(session)
        }

    suspend fun listSessions(): Result<List<AccountSession>> = this.request("list devices") {
        val session = checkNotNull(this.sessionManager.getTokens())
        val devices = linkedMapOf<String, DeviceResponse>()
        var offset = 0
        do {
            val page = this.accountApi.devices(limit = 200, offset = offset, session = session)
            page.items.forEach { devices[it.id] = it }
            offset += page.items.size
        } while (page.items.isNotEmpty() && offset < page.total)

        val current = checkNotNull(this.sessionManager.getTokens())
        check(current.sessionId === session.sessionId)
        val currentDeviceId = checkNotNull(current.deviceId)
        devices.values.filter { it.active }.map { device ->
            AccountSession.from(device, currentDeviceId)
        }
    }

    suspend fun revokeSession(deviceId: String): Result<Unit> = this.request("revoke device") {
        val session = checkNotNull(this.sessionManager.getTokens())
        check(deviceId != checkNotNull(session.deviceId))
        try {
            this.accountApi.revokeDevice(deviceId, session)
        } catch (failure: HttpException) {
            if (failure.code() != HTTP_NOT_FOUND) throw failure
            failure.response()?.errorBody()?.close()
        }
    }

    private suspend fun logout(operation: String, revoke: suspend (SessionTokens) -> Unit): Result<Unit> =
        this.request(operation) {
            val session = this.sessionManager.getTokens()
            if (session != null) revoke(session)
            this.sessionManager.resetAfterLogout(session)
        }

    private fun saveTokens(tokens: TokenResponse, email: String) {
        this.sessionManager.saveTokens(
            accessToken = checkNotNull(tokens.accessToken) { "Missing access token" },
            refreshToken = checkNotNull(tokens.refreshToken) { "Missing refresh token" },
            email = email
        )
    }

    private suspend fun <T> request(operation: String, call: suspend () -> T): Result<T> {
        return try {
            val value = call()
            if (BuildConfig.AUTH_DIAGNOSTICS) AuthenticationDiagnostics.logAccountSuccess(operation)
            Result.success(value)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: HttpException) {
            val detail = this.readErrorDetail(failure)
            if (BuildConfig.AUTH_DIAGNOSTICS) {
                AuthenticationDiagnostics.logAccountHttpError(operation, failure.code(), detail)
            }
            Result.failure(AccountRequestException(failure, detail))
        } catch (failure: Exception) {
            if (BuildConfig.AUTH_DIAGNOSTICS) AuthenticationDiagnostics.logAccountFailure(operation, failure)
            Result.failure(failure)
        }
    }

    private fun readErrorDetail(failure: HttpException): JsonElement? {
        val body = failure.response()?.errorBody() ?: return null
        return try {
            val payload = Json.parseToJsonElement(body.use { it.string() })
            (payload as? JsonObject)?.get("detail")
        } catch (_: IOException) {
            null
        } catch (_: SerializationException) {
            null
        }
    }
}
