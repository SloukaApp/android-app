package com.slouka.app.practice

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal enum class PracticeMode {
    @SerialName("forward")
    FORWARD,

    @SerialName("reverse")
    REVERSE
}
