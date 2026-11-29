package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class WordDefinitionResponse(
    val text: String,
    val examples: List<WordDefinitionExampleResponse> = emptyList()
)
