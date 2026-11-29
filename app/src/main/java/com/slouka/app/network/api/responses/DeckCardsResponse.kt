package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class DeckCardsResponse(
    val items: List<DeckCardListItemResponse>,
    val total: Long,
    val limit: Int,
    val offset: Long
)
