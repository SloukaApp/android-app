package com.slouka.app.ui.screens.home.model

import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckLinkVisibility
import com.slouka.app.decks.DeckVisibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeckEditorViewStateTest {
    private val deck = Deck("deck", "My deck", DeckVisibility.BY_LINK, DeckCardCounts(2, 2, 0))

    @Test
    fun renamingDoesNotResubmitTheOriginalVisibility() {
        val draft = DeckEditorViewState(original = deck).copy(name = "  New name  ")

        assertEquals("New name", draft.nameChange)
        assertNull(draft.visibilityChange)
    }

    @Test
    fun changingVisibilityDoesNotResubmitTheOriginalName() {
        val draft = DeckEditorViewState(original = deck).copy(visibility = DeckVisibility.PRIVATE)

        assertNull(draft.nameChange)
        assertEquals(DeckLinkVisibility.PRIVATE, draft.visibilityChange)
        assertNull(draft.copy(visibility = DeckVisibility.BY_LINK).visibilityChange)
    }
}
