package com.slouka.app.network.api.requests

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PasswordResetConfirmRequest(
    @SerialName("email")
    val email: String,

    @SerialName("code")
    val code: String,

    @SerialName("new_password")
    val newPassword: String
)
