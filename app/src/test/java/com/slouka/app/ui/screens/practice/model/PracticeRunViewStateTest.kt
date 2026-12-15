package com.slouka.app.ui.screens.practice.model

import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.practice.PracticeCardContent
import com.slouka.app.practice.PracticeFinishReason
import com.slouka.app.practice.PracticeMode
import com.slouka.app.practice.PracticeSession
import com.slouka.app.practice.PracticeSessionCard
import com.slouka.app.practice.ReviewGrade
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeRunViewStateTest {
    private val deck = Deck("deck", "Words", DeckVisibility.PRIVATE, DeckCardCounts(2, 2, 0))
    private val card = PracticeSessionCard(
        "one", "apple", "apple", 0, null, PracticeCardContent("яблык", listOf("Плод яблыні."))
    )
    private val session = PracticeSession(
        "session", deck.id, PracticeMode.FORWARD, "", null, null,
        listOf(card, card.copy(id = "two", position = 1)), 0, 0
    )
    private val run = PracticeRunViewState(deck, session.mode, session, card.id, isLoading = false)

    @Test
    fun canFinishBeforeRatingOrAfterAConfirmedAnswer() {
        assertTrue(this.run.canFinish)
        val answered = this.session.copy(
            cards = listOf(this.card.copy(grade = ReviewGrade.GOOD), this.session.cards.last()),
            answered = 1, successful = 1
        )
        assertTrue(this.run.copy(session = answered, chosenGrade = ReviewGrade.GOOD).canFinish)
    }

    @Test
    fun waitsForAnUnconfirmedRatingIncludingAfterResume() {
        assertFalse(this.run.copy(isSubmitting = true).canFinish)
        assertFalse(this.run.copy(chosenGrade = ReviewGrade.GOOD).canFinish)
        val pending = this.session.copy(cards = listOf(this.card.copy(pendingGrade = ReviewGrade.GOOD)))
        assertFalse(this.run.copy(session = pending).canFinish)
    }

    @Test
    fun cannotFinishWhileClosingOrAfterFinishing() {
        assertFalse(this.run.copy(session = null).canFinish)
        assertFalse(this.run.copy(isLoading = true).canFinish)
        assertFalse(this.run.copy(isClosing = true).canFinish)
        assertFalse(this.run.copy(finishConfirmation = PracticeFinishViewState(isFinishing = true)).canFinish)
        for (reason in PracticeFinishReason.entries) {
            assertFalse(this.run.copy(session = this.session.copy(finishReason = reason)).canFinish)
        }
    }
}
