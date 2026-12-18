package com.slouka.app.ui.screens.shareddeck.model

import com.slouka.app.decks.DeckCloneResult
import com.slouka.app.decks.SharedDeck
import com.slouka.app.decks.SharedDeckCard
import com.slouka.app.ui.UiText
import com.slouka.app.ui.errors.ErrorViewState

internal data class SharedDeckViewState(
    val deck: SharedDeck? = null,
    val cards: List<SharedDeckCard> = emptyList(),
    val totalCards: Long? = null,
    val openedCard: SharedDeckCardDetailsViewState? = null,
    val nextOffset: Long? = 0L,
    val isLoading: Boolean = false,
    val loadError: ErrorViewState? = null,
    val copyName: String? = null,
    val nameError: UiText? = null,
    val copyError: ErrorViewState? = null,
    val isCopying: Boolean = false,
    val clonedDeck: DeckCloneResult? = null
) {
    val listEnabled: Boolean get() = openedCard == null && copyName == null && clonedDeck == null
    val canLoadMore: Boolean get() = listEnabled && nextOffset != null && !isLoading && loadError == null
}
