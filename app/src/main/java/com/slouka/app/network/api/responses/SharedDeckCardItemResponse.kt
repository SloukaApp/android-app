package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class SharedDeckCardItemResponse(val id: String, val word: String)
