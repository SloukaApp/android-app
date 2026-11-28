package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class WordSearchEntryResponse(
    val word: String,
    val source: WordSourceResponse,
    val homonym: String?,
    val grammar: String?,
    val definitions: List<WordDefinitionResponse>
)
