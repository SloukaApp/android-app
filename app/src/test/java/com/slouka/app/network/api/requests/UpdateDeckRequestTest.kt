package com.slouka.app.network.api.requests

import com.slouka.app.decks.DeckLinkVisibility
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateDeckRequestTest {
    @Test
    fun encodesOnlyTheRequestedDeckChanges() {
        assertEquals("""{"name":"Renamed"}""", Json.encodeToString(UpdateDeckRequest(name = "Renamed")))
        assertEquals(
            """{"visibility":"by_link"}""",
            Json.encodeToString(UpdateDeckRequest(visibility = DeckLinkVisibility.BY_LINK))
        )
        assertEquals(
            """{"visibility":"private"}""",
            Json.encodeToString(UpdateDeckRequest(visibility = DeckLinkVisibility.PRIVATE))
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAnEmptyDeckPatch() {
        UpdateDeckRequest()
    }
}
