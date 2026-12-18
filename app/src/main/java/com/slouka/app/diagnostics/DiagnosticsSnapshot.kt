package com.slouka.app.diagnostics

import kotlin.time.Instant

internal data class DiagnosticsSnapshot(
    val network: NetworkTransport,
    val lastRequest: RequestRecord?,
    val lastRefresh: RequestRecord?,
    val accessExpiresAt: Instant?,
    val databaseVersion: Int?,
    val databaseBytes: Long?,
    val deckCount: Int?,
    val cardCount: Int?,
    val notificationPermission: Boolean,
    val remindersEnabled: Boolean,
    val scheduledAt: Long?,
    val errors: List<RequestRecord>
)
