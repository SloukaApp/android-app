package com.slouka.app.ui.screens.shareddeck.model

import com.slouka.app.decks.SharedDeckCard
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.words.WordMeaning

internal data class SharedDeckCardDetailsViewState(
    val card: SharedDeckCard,
    val meanings: List<WordMeaning>? = null,
    val loadError: ErrorViewState? = null,
    val isClosing: Boolean = false
)
