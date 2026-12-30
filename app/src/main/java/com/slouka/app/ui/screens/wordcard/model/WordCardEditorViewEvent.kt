package com.slouka.app.ui.screens.wordcard.model

import com.slouka.app.decks.DeckCardDetails
import com.slouka.app.words.WordCardSelection

internal sealed interface WordCardEditorViewEvent {
    data class AddCard(val deck: WordCardDeck) : WordCardEditorViewEvent
    data class AddFromSearch(val result: WordCardSelection, val deck: WordCardDeck?) : WordCardEditorViewEvent
    data class EditCard(
        val deck: WordCardDeck,
        val details: DeckCardDetails,
        val source: WordCardEditorSource
    ) : WordCardEditorViewEvent
    data class WordChanged(val value: String) : WordCardEditorViewEvent
    data class DefinitionChanged(val meaning: Int, val value: String) : WordCardEditorViewEvent
    data class DictionaryChanged(val meaning: Int, val value: String) : WordCardEditorViewEvent
    data class ExampleChanged(val meaning: Int, val example: Int, val value: String) : WordCardEditorViewEvent
    data class NoteChanged(val value: String) : WordCardEditorViewEvent
    data object AddMeaning : WordCardEditorViewEvent
    data class RemoveMeaning(val meaning: Int) : WordCardEditorViewEvent
    data class AddExample(val meaning: Int) : WordCardEditorViewEvent
    data class RemoveExample(val meaning: Int, val example: Int) : WordCardEditorViewEvent
    data object OpenDeckPicker : WordCardEditorViewEvent
    data object DismissDeckPicker : WordCardEditorViewEvent
    data object LoadMoreDecks : WordCardEditorViewEvent
    data object RetryDecks : WordCardEditorViewEvent
    data class DeckSelected(val deck: WordCardDeck) : WordCardEditorViewEvent
    data object Save : WordCardEditorViewEvent
    data object Dismiss : WordCardEditorViewEvent
    data object Closed : WordCardEditorViewEvent
}
