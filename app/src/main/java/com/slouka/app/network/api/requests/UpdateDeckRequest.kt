package com.slouka.app.network.api.requests

import com.slouka.app.decks.DeckLinkVisibility
import kotlinx.serialization.Serializable

@Serializable
internal data class UpdateDeckRequest(
    val name: String? = null,
    val visibility: DeckLinkVisibility? = null
) {
    init {
        require(this.name != null || this.visibility != null)
    }
}
