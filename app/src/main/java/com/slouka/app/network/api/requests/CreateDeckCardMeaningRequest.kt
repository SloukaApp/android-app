package com.slouka.app.network.api.requests

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class CreateDeckCardMeaningRequest(
    val definition: String,
    @SerialName("dictionary_name")
    val dictionaryName: String?,
    val examples: List<String>
)
