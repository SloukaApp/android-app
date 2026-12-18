package com.slouka.app.ui.screens.wordcard.model

import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.words.WordMeaning

internal data class WordCardEditorViewState(
    val word: String,
    val meanings: List<WordMeaning>,
    val source: WordCardEditorSource = WordCardEditorSource.CARD_LIST,
    val note: String = "",
    val cardId: String? = null,
    val deck: WordCardDeck? = null,
    val decks: List<WordCardDeck> = emptyList(),
    val nextDeckOffset: Long? = 0L,
    val isDeckPickerOpen: Boolean = false,
    val isLoadingDecks: Boolean = false,
    val deckLoadError: ErrorViewState? = null,
    val isSaving: Boolean = false,
    val isClosing: Boolean = false,
    val error: ErrorViewState? = null,
    val fieldErrors: Map<WordCardField, Int> = emptyMap(),
    val invalidAttempt: Int = 0
) {
    val isEditing: Boolean get() = this.cardId != null
}
