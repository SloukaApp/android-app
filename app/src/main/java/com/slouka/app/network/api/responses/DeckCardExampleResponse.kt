package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class DeckCardExampleResponse(val id: String, val text: String)
