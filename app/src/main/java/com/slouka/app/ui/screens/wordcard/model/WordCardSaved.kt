package com.slouka.app.ui.screens.wordcard.model

import com.slouka.app.decks.DeckCardDetails

internal data class WordCardSaved(val deckId: String, val details: DeckCardDetails, val isNewCard: Boolean)
