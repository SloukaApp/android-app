package com.slouka.app.network.api.requests

import kotlinx.serialization.Serializable

@Serializable
internal data class CreateDeckCardRequest(val word: String, val meanings: List<CreateDeckCardMeaningRequest>)
