package com.slouka.app.ui.hints

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HintsViewStateTest {
    @Test
    fun onlyOnePaneCanShowAHintAtATime() {
        val first = HintsViewState().offer(FeatureHint.DECK_MENU)
        assertEquals(FeatureHint.DECK_MENU, first.active)
        assertEquals(first, first.offer(FeatureHint.CARD_MENU))
        val next = first.discover(FeatureHint.DECK_MENU).offer(FeatureHint.CARD_MENU)
        assertEquals(FeatureHint.CARD_MENU, next.active)
    }

    @Test
    fun showingOnceIsEnoughEvenAfterReopening() {
        val shown = HintsViewState().offer(FeatureHint.CALENDAR_SWIPE)
        val restored = HintsViewState(seen = shown.seen)
        assertNull(restored.offer(FeatureHint.CALENDAR_SWIPE).active)
    }

    @Test
    fun actionBeforeHintOrDuringTourPreventsLaterPrompt() {
        val discovered = HintsViewState().discover(FeatureHint.SEARCH_SWIPE)
        assertNull(discovered.offer(FeatureHint.SEARCH_SWIPE).active)
        assertEquals(FeatureHint.SEARCH_COMPLETION, discovered.offer(FeatureHint.SEARCH_COMPLETION).active)
    }

    @Test
    fun onlyTheMatchingActionClosesAHint() {
        val shown = HintsViewState().offer(FeatureHint.SEARCH_COMPLETION)
        val other = shown.discover(FeatureHint.SEARCH_SWIPE)
        assertEquals(FeatureHint.SEARCH_COMPLETION, other.active)
        assertNull(other.discover(FeatureHint.SEARCH_COMPLETION).active)
    }

    @Test
    fun disabledHintsDoNotUseUpUnseenTips() {
        val disabled = HintsViewState(enabled = false)
        assertEquals(disabled, disabled.offer(FeatureHint.FINISH_PRACTICE))
    }
}
