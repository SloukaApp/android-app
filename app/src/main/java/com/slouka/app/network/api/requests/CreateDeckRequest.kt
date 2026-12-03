package com.slouka.app.network.api.requests

import kotlinx.serialization.Serializable

@Serializable
internal data class CreateDeckRequest(val name: String)
