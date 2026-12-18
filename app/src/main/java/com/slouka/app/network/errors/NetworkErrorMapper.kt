package com.slouka.app.network.errors

import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

internal fun Throwable.networkFailure(): NetworkFailure {
    // Account requests wrap the Retrofit exception to preserve the server's detail.
    for (failure in generateSequence(this) { it.cause }) {
        when (failure) {
            is CancellationException -> throw failure
            is UnknownHostException, is NoRouteToHostException, is ConnectException ->
                return NetworkFailure(NetworkError.CONNECTION)
            is SocketTimeoutException -> return NetworkFailure(NetworkError.TIMEOUT)
            is HttpException -> return failure.httpFailure()
        }
    }
    return NetworkFailure(NetworkError.UNKNOWN)
}

private fun HttpException.httpFailure(): NetworkFailure {
    val error = when (this.code()) {
        400, 422 -> NetworkError.INVALID_INPUT
        401 -> NetworkError.UNAUTHORIZED
        403 -> NetworkError.FORBIDDEN
        404 -> NetworkError.NOT_FOUND
        408, 504 -> NetworkError.TIMEOUT
        409 -> NetworkError.CONFLICT
        429 -> NetworkError.RATE_LIMIT
        in 500..599 -> NetworkError.SERVER
        else -> NetworkError.UNKNOWN
    }
    val retryAfter = if (error == NetworkError.RATE_LIMIT || this.code() == 503) {
        this.response()?.headers()?.get("Retry-After")?.trim()?.toIntOrNull()?.takeIf { it > 0 }
    } else null
    return NetworkFailure(error, retryAfter)
}
