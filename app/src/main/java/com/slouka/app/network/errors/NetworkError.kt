package com.slouka.app.network.errors

enum class NetworkError {
    CONNECTION,
    TIMEOUT,
    UNAUTHORIZED,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
    INVALID_INPUT,
    RATE_LIMIT,
    SERVER,
    UNKNOWN
}
