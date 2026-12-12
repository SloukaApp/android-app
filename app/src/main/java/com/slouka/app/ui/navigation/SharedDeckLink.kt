package com.slouka.app.ui.navigation

import com.slouka.app.network.SloukaApiBaseUrl
import java.util.UUID
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal object SharedDeckLink {
    private val baseUrl = SloukaApiBaseUrl.toHttpUrl()

    fun url(deckId: String): String = this.baseUrl.newBuilder()
        .addPathSegment("decks")
        .addPathSegment(deckId)
        .addPathSegment("shared")
        .build().toString()

    fun deckId(url: String): String? {
        val link = url.toHttpUrlOrNull() ?: return null
        if (link.scheme != this.baseUrl.scheme || link.host != this.baseUrl.host || link.port != this.baseUrl.port ||
            link.username.isNotEmpty() || link.password.isNotEmpty()
        ) return null

        val prefix = this.baseUrl.pathSegments.dropLast(1) + "decks"
        val path = link.pathSegments
        if (path.size != prefix.size + 2 || path.dropLast(2) != prefix || path.last() != "shared") return null

        val segment = path[prefix.size]
        return try {
            UUID.fromString(segment).toString().takeIf { it.equals(segment, ignoreCase = true) }
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
