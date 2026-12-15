package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class WordSynonymsEntryResponse(
    val word: String,
    val source: WordSourceResponse,
    val synonyms: String
)
