package com.slouka.app.practice

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal enum class PracticeFinishReason {
    @SerialName("completed")
    COMPLETED,

    @SerialName("interrupted")
    INTERRUPTED,

    @SerialName("deck_deleted")
    DECK_DELETED
}
