package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class DevicesResponse(
    val items: List<DeviceResponse>,
    val total: Int
)
