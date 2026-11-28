package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class WordSourceResponse(
    @SerialName("dictionary_id")
    val dictionaryId: String,
    @SerialName("dictionary_name")
    val dictionaryName: String,
    @SerialName("article_id")
    val articleId: String
)
