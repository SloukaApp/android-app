package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class SharedDeckCardsResponse(
    val items: List<SharedDeckCardItemResponse>,
    val total: Long,
    val limit: Int,
    val offset: Long
)
