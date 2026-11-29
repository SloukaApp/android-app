package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class DeckCardMeaningResponse(
    val id: String,
    val definition: String,
    @SerialName("dictionary_name")
    val dictionaryName: String?,
    val examples: List<DeckCardExampleResponse>
)
