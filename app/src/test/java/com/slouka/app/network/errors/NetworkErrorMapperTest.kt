package com.slouka.app.network.errors

import com.slouka.app.account.exceptions.AccountRequestException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class NetworkErrorMapperTest {
    @Test
    fun distinguishesNetworkFailuresFromUnrelatedErrors() {
        assertEquals(NetworkError.CONNECTION, UnknownHostException().networkFailure().error)
        assertEquals(NetworkError.CONNECTION, ConnectException().networkFailure().error)
        assertEquals(NetworkError.TIMEOUT, SocketTimeoutException().networkFailure().error)
        assertEquals(NetworkError.UNKNOWN, IOException("Session changed").networkFailure().error)
        assertEquals(NetworkError.UNKNOWN, IllegalStateException().networkFailure().error)
    }

    @Test
    fun mapsHttpErrorsWithoutDependingOnTheServerMessage() {
        val codes = mapOf(
            400 to NetworkError.INVALID_INPUT,
            401 to NetworkError.UNAUTHORIZED,
            403 to NetworkError.FORBIDDEN,
            404 to NetworkError.NOT_FOUND,
            408 to NetworkError.TIMEOUT,
            409 to NetworkError.CONFLICT,
            422 to NetworkError.INVALID_INPUT,
            429 to NetworkError.RATE_LIMIT,
            500 to NetworkError.SERVER,
            503 to NetworkError.SERVER,
            504 to NetworkError.TIMEOUT
        )
        codes.forEach { (status, expected) -> assertEquals(expected, httpError(status).networkFailure().error) }
    }

    @Test
    fun readsRetryAfterOnWrappedAndDirectRequests() {
        val account = AccountRequestException(httpError(429, "12"), null)
        assertEquals(NetworkFailure(NetworkError.RATE_LIMIT, 12), account.networkFailure())
        assertEquals(3, httpError(503, "3").networkFailure().retryAfterSeconds)
        assertNull(httpError(409, "4").networkFailure().retryAfterSeconds)
        for (value in listOf(null, "0", "-2", "later", "99999999999")) {
            assertNull(httpError(429, value).networkFailure().retryAfterSeconds)
        }
    }

    @Test(expected = CancellationException::class)
    fun cancellationIsNotAVisibleError() {
        CancellationException().networkFailure()
    }

    private fun httpError(status: Int, retryAfter: String? = null): HttpException {
        val response = okhttp3.Response.Builder()
            .request(Request.Builder().url("https://example.test/").build())
            .protocol(Protocol.HTTP_1_1)
            .code(status)
            .message("Request failed")
        if (retryAfter != null) response.header("Retry-After", retryAfter)
        return HttpException(Response.error<Unit>("{}".toResponseBody(), response.build()))
    }
}
