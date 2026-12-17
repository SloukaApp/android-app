package com.slouka.app.ui.screens.home.model

import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.ui.UiText
import com.slouka.app.ui.errors.ErrorViewState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class DecksViewStateTest {
    private val deck = Deck("id", "Deck", DeckVisibility.PRIVATE, DeckCardCounts(2, 1, 1))
    private val error = ErrorViewState(UiText.Raw("Request failed"))

    @Test
    fun cachedFirstPageFailureDoesNotTriggerAutomaticPagination() {
        val state = DecksViewState(decks = listOf(deck), pageError = error)
        assertEquals(error, state.bannerError)
        assertFalse(state.canLoadMore)
    }

    @Test
    fun refreshTemporarilyTakesPriorityOverFailedPagination() {
        val state = DecksViewState(decks = listOf(deck), nextOffset = 1L, pageError = error)
        val refresh = ErrorViewState(UiText.Raw("Refresh failed"))
        assertNull(state.bannerError)
        assertFalse(state.canLoadMore)
        val failed = state.copy(refreshError = refresh)
        assertEquals(refresh, failed.bannerError)
        assertEquals(error, failed.copy(refreshError = null).failure)
    }

    @Test
    fun countdownRoundsUpAndStopsAtTheDeadline() {
        val limited = error.copy(retryAtMillis = 10_000L)
        assertEquals(4, limited.remainingSeconds(6_000L))
        assertEquals(1, limited.remainingSeconds(9_999L))
        assertEquals(0, limited.remainingSeconds(10_000L))
        assertEquals(0, limited.remainingSeconds(11_000L))
    }
}
