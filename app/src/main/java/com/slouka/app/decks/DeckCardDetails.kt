package com.slouka.app.decks

import com.slouka.app.words.WordMeaning

data class DeckCardDetails(val card: DeckCard, val meanings: List<WordMeaning>, val note: String?)
