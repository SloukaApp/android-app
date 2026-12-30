package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class WordDefinitionResponse(
    val source: String,
    val locator: String,
    val text: String,
    val number: String?,
    val labels: List<String>,
    val notes: List<String>,
    val examples: List<WordDefinitionExampleResponse>,
    val reference: String?,
    @SerialName("reference_number") val referenceNumber: String?
)
