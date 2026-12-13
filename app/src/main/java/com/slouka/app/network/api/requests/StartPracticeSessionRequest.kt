package com.slouka.app.network.api.requests

import com.slouka.app.practice.PracticeMode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class StartPracticeSessionRequest(
    @SerialName("deck_id")
    val deckId: String,
    val mode: PracticeMode
)
