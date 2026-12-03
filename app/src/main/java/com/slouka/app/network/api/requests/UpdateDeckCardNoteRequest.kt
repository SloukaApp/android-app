package com.slouka.app.network.api.requests

import kotlinx.serialization.Serializable

@Serializable
internal data class UpdateDeckCardNoteRequest(val note: String?)
