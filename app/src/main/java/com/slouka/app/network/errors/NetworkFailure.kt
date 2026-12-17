package com.slouka.app.network.errors

internal data class NetworkFailure(
    val error: NetworkError,
    val retryAfterSeconds: Int? = null
)
