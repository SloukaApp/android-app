package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class SharedDeckResponse(val id: String, val name: String)
