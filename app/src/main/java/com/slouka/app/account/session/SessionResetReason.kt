package com.slouka.app.account.session

internal enum class SessionResetReason {
    INVALIDATED,
    LOGOUT,
    PASSWORD_CHANGE_PENDING,
    PASSWORD_CHANGED
}
