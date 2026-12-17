package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class WordSearchResponse<T>(
    val items: List<T>,
    val pagination: WordSearchPaginationResponse,
    val suggestions: List<String> = emptyList()
)
