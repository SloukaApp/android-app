package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class WordSearchResponse(
    val items: List<WordSearchEntryResponse>,
    val pagination: WordSearchPaginationResponse
)
