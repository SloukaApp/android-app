package com.slouka.app.ui.screens.practice.model

import com.slouka.app.decks.Deck
import com.slouka.app.practice.PracticeMode

internal data class PracticeViewState(
    val deck: Deck? = null,
    val mode: PracticeMode = PracticeMode.FORWARD,
    val hasActiveSession: Boolean = false,
    val run: PracticeRunViewState? = null
)
