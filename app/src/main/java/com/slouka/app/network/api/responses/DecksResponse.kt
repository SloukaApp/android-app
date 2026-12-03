package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class DecksResponse(
    val items: List<DeckListItemResponse>,
    val total: Long,
    val limit: Int,
    val offset: Long
)
