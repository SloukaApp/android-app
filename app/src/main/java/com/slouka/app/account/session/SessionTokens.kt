package com.slouka.app.account.session

import kotlin.io.encoding.Base64
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal class SessionTokens(
    val accessToken: String,
    val refreshToken: String,
    val email: String? = null,
    val sessionId: Any = Any()
) {
    // The server validates the token. This claim identifies the current row in the device list.
    val deviceId: String?
        get() = this.claim("device_id")

    val expiresAt: Instant?
        get() = this.claim("exp")?.toLongOrNull()?.let { Instant.fromEpochSeconds(it) }

    private fun claim(name: String): String? {
        val payload = accessToken.split('.', limit = 3).getOrNull(1) ?: return null
        return try {
            val decoder = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)
            val claims = Json.parseToJsonElement(decoder.decode(payload).decodeToString()) as? JsonObject
            (claims?.get(name) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
