package com.slouka.app.ui.screens.shareddeck.model

import com.slouka.app.decks.DeckCloneResult
import com.slouka.app.decks.SharedDeck
import com.slouka.app.decks.SharedDeckCard
import com.slouka.app.ui.UiText

internal data class SharedDeckViewState(
    val deck: SharedDeck? = null,
    val cards: List<SharedDeckCard> = emptyList(),
    val openedCard: SharedDeckCardDetailsViewState? = null,
    val nextOffset: Long? = 0L,
    val isLoading: Boolean = false,
    val loadError: UiText? = null,
    val copyName: String? = null,
    val nameError: UiText? = null,
    val copyError: UiText? = null,
    val isCopying: Boolean = false,
    val clonedDeck: DeckCloneResult? = null
) {
    val listEnabled: Boolean get() = openedCard == null && copyName == null && clonedDeck == null
    val canLoadMore: Boolean get() = listEnabled && nextOffset != null && !isLoading && loadError == null
}
