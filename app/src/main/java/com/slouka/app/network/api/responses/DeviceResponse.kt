package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class DeviceResponse(
    val id: String,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("last_authorized_at")
    val lastAuthorizedAt: String,
    val active: Boolean
)
