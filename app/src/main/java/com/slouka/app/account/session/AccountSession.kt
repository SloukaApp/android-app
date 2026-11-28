package com.slouka.app.account.session

import kotlin.time.Instant

data class AccountSession(
    val id: String,
    val lastAuthorizedAt: Instant,
    val isCurrent: Boolean
)
