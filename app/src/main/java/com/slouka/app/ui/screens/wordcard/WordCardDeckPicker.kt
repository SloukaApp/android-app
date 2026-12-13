package com.slouka.app.ui.screens.wordcard

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.slouka.app.R
import com.slouka.app.ui.screens.wordcard.model.WordCardDeck
import com.slouka.app.ui.screens.wordcard.model.WordCardEditorViewEvent
import com.slouka.app.ui.screens.wordcard.model.WordCardEditorViewState
import com.slouka.app.ui.views.cards.DeckPickerSheet

@Composable
internal fun WordCardDeckPicker(state: WordCardEditorViewState, onEvent: (WordCardEditorViewEvent) -> Unit) {
    DeckPickerSheet(
        decks = state.decks,
        deckId = WordCardDeck::id,
        deckName = WordCardDeck::name,
        selectedId = state.deck?.id,
        nextOffset = state.nextDeckOffset,
        isLoading = state.isLoadingDecks,
        loadError = state.deckLoadError,
        emptyMessage = stringResource(R.string.word_card_editor_no_decks),
        onSelect = { onEvent(WordCardEditorViewEvent.DeckSelected(it)) },
        onDismiss = { onEvent(WordCardEditorViewEvent.DismissDeckPicker) },
        onLoadMore = { onEvent(WordCardEditorViewEvent.LoadMoreDecks) },
        onRetry = { onEvent(WordCardEditorViewEvent.RetryDecks) }
    )
}
