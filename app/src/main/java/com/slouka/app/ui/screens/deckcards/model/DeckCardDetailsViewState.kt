package com.slouka.app.ui.screens.deckcards.model

import com.slouka.app.decks.DeckCard
import com.slouka.app.decks.DeckCardDetails
import com.slouka.app.ui.errors.ErrorViewState

internal data class DeckCardDetailsViewState(
    val card: DeckCard,
    val details: DeckCardDetails? = null,
    val loadError: ErrorViewState? = null,
    val isClosing: Boolean = false,
    val opensEditor: Boolean = false,
    val isProgressExpanded: Boolean = false
) {
    val progress = this.details?.let { CardLearningProgress.from(it.card) }
}
