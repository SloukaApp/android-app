package com.slouka.app.ui.screens.deckcards.model

import com.slouka.app.decks.DeckCard
import com.slouka.app.decks.DeckCardDetails
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardLearningProgressTest {
    private val card = DeckCard(
        id = "one", word = "яблык", isNew = false, interval = 6, repetitions = 2,
        nextReviewAt = "2026-12-22T01:10:00+03:00", learnedAt = "2026-12-14T22:10:00.123456Z"
    )

    @Test
    fun newCardHasNoReviewHistory() {
        val progress = CardLearningProgress.from(this.card.copy(isNew = true, repetitions = 0, interval = 0))
        assertEquals(CardLearningProgress(isNew = true), progress)
    }

    @Test
    fun usesScheduleFromCardDetailsAndPreservesExpansionOnRefresh() {
        val details = DeckCardDetails(this.card, emptyList(), null)
        val state = DeckCardDetailsViewState(this.card, details)
        assertFalse(state.isProgressExpanded)
        val progress = checkNotNull(state.progress)
        assertEquals(2, progress.consecutiveSuccesses)
        assertEquals(6, progress.intervalDays)
        assertEquals(Instant.parse("2026-12-21T22:10:00Z"), progress.nextReviewAt)
        assertEquals(Instant.parse("2026-12-14T22:10:00.123456Z"), progress.firstSuccessAt)

        val expanded = state.copy(isProgressExpanded = true)
        val refreshed = expanded.copy(details = details.copy(card = this.card.copy(repetitions = 0, interval = 1)))
        assertTrue(refreshed.isProgressExpanded)
        assertEquals(0, refreshed.progress?.consecutiveSuccesses)
        assertEquals(progress.firstSuccessAt, refreshed.progress?.firstSuccessAt)
    }

    @Test
    fun unsuccessfulFirstReviewHasAnIntervalButNoFirstSuccess() {
        val progress = CardLearningProgress.from(this.card.copy(learnedAt = null, repetitions = 0, interval = 1))
        assertFalse(progress.isNew)
        assertNull(progress.firstSuccessAt)
        assertEquals(0, progress.consecutiveSuccesses)
        assertEquals(1, progress.intervalDays)
    }

    @Test
    fun incompleteScheduleDoesNotInventReviewDates() {
        val progress = CardLearningProgress.from(this.card.copy(nextReviewAt = "invalid", interval = null))
        assertNull(progress.nextReviewAt)
        assertNull(progress.intervalDays)
        assertEquals(2, progress.consecutiveSuccesses)
    }
}
