package com.slouka.app.account.session

import com.slouka.app.account.crypto.SecureAccountStorage

internal fun testSessionManager(storage: SecureAccountStorage): SessionManager {
    val session = SessionManager(
        storage = { storage },
        reminders = { error("Repository tests must not change device reminders") }
    )
    session.saveTokens("test-access", "test-refresh")
    return session
}
