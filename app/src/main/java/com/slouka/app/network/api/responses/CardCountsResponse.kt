package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class CardCountsResponse(
    val total: Int,
    val new: Int,
    val due: Int
)
