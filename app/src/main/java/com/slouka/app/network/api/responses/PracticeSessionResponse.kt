package com.slouka.app.network.api.responses

import com.slouka.app.practice.PracticeFinishReason
import com.slouka.app.practice.PracticeMode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class PracticeSessionResponse(
    val id: String,
    @SerialName("deck_id")
    val deckId: String?,
    val mode: PracticeMode,
    @SerialName("started_at")
    val startedAt: String,
    @SerialName("finished_at")
    val finishedAt: String?,
    @SerialName("finish_reason")
    val finishReason: PracticeFinishReason?,
    val cards: List<PracticeSessionCardResponse>,
    val answered: Int,
    val successful: Int
)
