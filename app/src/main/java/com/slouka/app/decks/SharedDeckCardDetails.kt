package com.slouka.app.decks

import com.slouka.app.words.WordMeaning

data class SharedDeckCardDetails(val card: SharedDeckCard, val meanings: List<WordMeaning>)
