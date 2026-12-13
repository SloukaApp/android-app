package com.slouka.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedDeckLinkTest {
    private val deckId = "713c7ad3-ce5e-4c8c-8cd0-150ed89a568a"

    @Test
    fun linksSentByTheAppResolveToTheirDeckId() {
        val url = SharedDeckLink.url(this.deckId)
        assertEquals(this.deckId, SharedDeckLink.deckId(url))
        assertEquals(this.deckId, SharedDeckLink.deckId("$url?source=chat"))
    }

    @Test
    fun ignoresOtherHostsPathsAndInvalidIds() {
        val path = "/api/v1/decks/${this.deckId}/shared"
        assertNull(SharedDeckLink.deckId("https://example.com$path"))
        assertNull(SharedDeckLink.deckId("http://api.slouka.csmmark.me$path"))
        assertNull(SharedDeckLink.deckId("https://api.slouka.csmmark.me$path/cards/"))
        assertNull(SharedDeckLink.deckId(SharedDeckLink.url("1-1-1-1-1")))
    }
}
