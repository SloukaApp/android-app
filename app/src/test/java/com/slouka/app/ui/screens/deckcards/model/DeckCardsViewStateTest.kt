package com.slouka.app.ui.screens.deckcards.model

import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckVisibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeckCardsViewStateTest {
    private val first = Deck("1", "First", DeckVisibility.PRIVATE, DeckCardCounts(0, 0, 0))
    private val second = this.first.copy(id = "2", name = "Second")

    @Test
    fun opensFirstAvailableDeckWhenNothingIsSelected() {
        val state = DeckCardsViewState()
        assertEquals(this.first, state.selectedDeck(listOf(this.first, this.second), complete = false))
    }

    @Test
    fun keepsSelectionDuringPaginationAndReadsUpdatedName() {
        val state = DeckCardsViewState(deckId = this.second.id, deckName = "Old")
        assertNull(state.selectedDeck(listOf(this.first), complete = false))
        assertEquals(this.second, state.selectedDeck(listOf(this.first, this.second), complete = true))
    }

    @Test
    fun replacesMissingSelectionOnlyAfterTheLastPage() {
        val state = DeckCardsViewState(deckId = this.second.id)
        assertEquals(this.first, state.selectedDeck(listOf(this.first), complete = true))
        assertNull(state.selectedDeck(emptyList(), complete = true))
    }
}
