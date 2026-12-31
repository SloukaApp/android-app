package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class WordPageResponse(
    val query: String,
    val items: List<WordSummaryResponse>,
    val total: Int,
    val limit: Int,
    val offset: Int,
    val suggestions: List<String>
)

@Serializable
internal data class WordSummaryResponse(
    val id: String,
    val lemma: String,
    val homonym: String?,
    @SerialName("part_of_speech") val partOfSpeech: String?,
    val preview: String?,
    val matches: List<WordReadingResponse>
)

@Serializable
internal data class WordReadingResponse(
    val kind: String,
    val spelling: String,
    val tag: String? = null,
    val features: Map<String, String> = emptyMap()
)
