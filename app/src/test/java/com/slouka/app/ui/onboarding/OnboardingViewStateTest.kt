package com.slouka.app.ui.onboarding

import com.slouka.app.network.api.responses.AccountProfileResponse
import com.slouka.app.ui.screens.home.model.HomePage
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingViewStateTest {
    @Test
    fun profileUsesServerCompletionFlag() {
        val json = Json { ignoreUnknownKeys = true }
        val profile = json.decodeFromString<AccountProfileResponse>(
            """{"id":"account","onboarding_completed":true,"email_confirmed":true}"""
        )
        assertTrue(profile.onboardingCompleted)
    }

    @Test
    fun newAccountFollowsRealActions() {
        var state = OnboardingViewState(step = OnboardingStep.WELCOME).reduce(OnboardingViewEvent.Next)
        assertEquals(OnboardingStep.DECKS, state.step)
        state = state.reduce(OnboardingViewEvent.PageChanged(HomePage.DECKS))
        assertEquals(OnboardingStep.CREATE, state.step)
        state = state.reduce(OnboardingViewEvent.DeckCreated)
        assertEquals(OnboardingStep.SEARCH, state.step)
        state = state.reduce(OnboardingViewEvent.CardSaved)
        assertEquals(OnboardingStep.HOME, state.step)
        state = state.reduce(OnboardingViewEvent.PageChanged(HomePage.HOME))
        assertEquals(OnboardingStep.PRACTICE, state.step)
        state = state.reduce(OnboardingViewEvent.PracticeClosed)
        assertEquals(OnboardingStep.STREAK, state.step)
        state = state.reduce(OnboardingViewEvent.Next)
        assertEquals(OnboardingStep.FINISH, state.step)
        assertTrue(state.createdDeck && state.addedCard)
        assertNull(state.reduce(OnboardingViewEvent.Next).step)
    }

    @Test
    fun addingCardClosesSearchOnlyOnceAndKeepsFinishMessage() {
        val saved = OnboardingViewState(step = OnboardingStep.SEARCH).reduce(OnboardingViewEvent.CardSaved)
        assertTrue(saved.closeSearchPending)
        val closed = saved.reduce(OnboardingViewEvent.SearchClosed)
        assertFalse(closed.closeSearchPending)
        assertTrue(closed.addedCard)
        assertEquals(closed, closed.reduce(OnboardingViewEvent.CardSaved))
        assertFalse(saved.reduce(OnboardingViewEvent.Done).closeSearchPending)
        val finished = closed.copy(step = OnboardingStep.FINISH).reduce(OnboardingViewEvent.Next)
        assertFalse(finished.addedCard)
        assertFalse(finished.reduce(OnboardingViewEvent.CardSaved).closeSearchPending)
    }

    @Test
    fun existingDeckSkipsCreationExceptOnReplay() {
        val state = OnboardingViewState(step = OnboardingStep.DECKS, hasDecks = true)
        val open = OnboardingViewEvent.PageChanged(HomePage.DECKS)
        assertEquals(OnboardingStep.SEARCH, state.reduce(open).step)
        val replay = state.reduce(OnboardingViewEvent.Replay).reduce(OnboardingViewEvent.Next).reduce(open)
        assertTrue(replay.replay)
        assertEquals(OnboardingStep.CREATE, replay.step)
    }

    @Test
    fun navigationAloneDoesNotRecordChanges() {
        var state = OnboardingViewState(step = OnboardingStep.WELCOME)
        repeat(OnboardingStep.entries.size) {
            state = state.reduce(OnboardingViewEvent.Next)
        }
        assertNull(state.step)
        assertFalse(state.createdDeck || state.addedCard)
        assertEquals(state, state.reduce(OnboardingViewEvent.CardSaved))
        assertEquals(state, state.reduce(OnboardingViewEvent.DeckCreated))
    }

    @Test
    fun skipClosesTourFromEveryStep() {
        for (step in OnboardingStep.entries) {
            assertNull(OnboardingViewState(step = step).reduce(OnboardingViewEvent.Done).step)
        }
    }
}
