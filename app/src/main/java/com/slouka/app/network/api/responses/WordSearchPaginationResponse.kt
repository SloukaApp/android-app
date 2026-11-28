package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class WordSearchPaginationResponse(
    @SerialName("upstream_total")
    val total: Int,
    @SerialName("upstream_relation")
    val relation: String
)
