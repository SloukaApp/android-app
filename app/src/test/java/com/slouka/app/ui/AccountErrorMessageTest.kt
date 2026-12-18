package com.slouka.app.ui

import com.slouka.app.R
import com.slouka.app.account.exceptions.AccountRequestException
import com.slouka.app.network.errors.NetworkError
import java.net.SocketTimeoutException
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class AccountErrorMessageTest {
    @Test
    fun keepsTheSpecificSignInMessageForKnownDetails() {
        val http = HttpException(Response.error<Unit>(401, "{}".toResponseBody()))
        val failure = AccountRequestException(http, JsonPrimitive("Invalid credentials"))
        assertEquals(UiText.Resource(R.string.login_error_invalid_credentials), failure.accountErrorMessage(R.string.login_error_request))
    }

    @Test
    fun mapsUnknownDetailsWithoutShowingServerText() {
        val http = HttpException(Response.error<Unit>(503, "{}".toResponseBody()))
        val failure = AccountRequestException(http, JsonPrimitive("Details for server logs"))
        val state = failure.accountErrorState(R.string.sessions_error_load)
        assertEquals(NetworkError.SERVER, state.reason)
        assertEquals(UiText.Resource(R.string.sessions_error_load), state.title)
        assertEquals(UiText.Resource(R.string.network_server), state.description)
    }

    @Test
    fun usesTheNetworkCauseOrFallsBackToTheAction() {
        val action = R.string.password_reset_error_send
        assertEquals(UiText.Resource(R.string.network_timeout), SocketTimeoutException().accountErrorMessage(action))
        assertEquals(UiText.Resource(action), IllegalStateException().accountErrorMessage(action))
    }
}
