package com.slouka.app.network.api.requests

import kotlinx.serialization.Serializable

@Serializable
internal data class UpdateDeckCardMeaningRequest(val definition: String)
