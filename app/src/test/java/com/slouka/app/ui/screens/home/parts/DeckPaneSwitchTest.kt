package com.slouka.app.ui.screens.home.parts

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

class DeckPaneSwitchTest {
    private val viewport = Rect(80f, 60f, 500f, 380f)
    private val target = Rect(96f, 220f, 484f, 300f)
    private val reference = DeckCardAnchor("new", this.target, this.target)

    @Test
    fun gathersAtPreviousRowInScreenCoordinates() {
        val anchor = deckGatherAnchor("old", this.viewport, this.reference, rowTop = 16, rowHeight = 88, above = false)
        assertEquals("old", anchor.id)
        assertEquals(Rect(96f, 76f, 484f, 164f), anchor.front)
    }

    @Test
    fun followsPreviousDeckPastEitherEdge() {
        val above = deckGatherAnchor("old", this.viewport, this.reference, null, null, above = true)
        val below = deckGatherAnchor("old", this.viewport, this.reference, null, null, above = false)
        assertEquals(this.viewport.top, above.front.bottom, 0f)
        assertEquals(this.viewport.bottom, below.front.top, 0f)
    }
}
