package com.slouka.app.ui.screens.practice.model

import com.slouka.app.decks.Deck
import com.slouka.app.practice.PracticeMode
import com.slouka.app.practice.ReviewGrade

internal sealed interface PracticeViewEvent {
    data class DecksChanged(val decks: List<Deck>, val hasMore: Boolean) : PracticeViewEvent
    data class DeckSelected(val deck: Deck) : PracticeViewEvent
    data class ModeSelected(val mode: PracticeMode) : PracticeViewEvent
    data object Start : PracticeViewEvent
    data object Retry : PracticeViewEvent
    data class Rated(val grade: ReviewGrade) : PracticeViewEvent
    data object ShowAnswer : PracticeViewEvent
    data object Next : PracticeViewEvent
    data object RequestFinish : PracticeViewEvent
    data object DismissFinish : PracticeViewEvent
    data object ConfirmFinish : PracticeViewEvent
    data object Dismiss : PracticeViewEvent
    data object Closed : PracticeViewEvent
}
