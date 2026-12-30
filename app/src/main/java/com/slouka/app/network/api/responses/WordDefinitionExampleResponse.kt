package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class WordDefinitionExampleResponse(val text: String, val citation: String?)
