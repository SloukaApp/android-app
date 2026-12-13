package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class PracticeCardContentResponse(val word: String, val definitions: List<String>)
