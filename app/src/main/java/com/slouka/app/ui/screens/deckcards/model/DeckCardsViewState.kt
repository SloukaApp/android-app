package com.slouka.app.ui.screens.deckcards.model

import com.slouka.app.decks.DeckCard
import com.slouka.app.ui.UiText

internal data class DeckCardsViewState(
    val deckId: String? = null,
    val deckName: String = "",
    val cards: List<DeckCard> = emptyList(),
    val nextOffset: Long? = 0L,
    val isLoading: Boolean = false,
    val loadError: UiText? = null,
    val menuCardId: String? = null,
    val openedCard: DeckCardDetailsViewState? = null
) {
    val canLoadMore: Boolean
        get() = cards.isNotEmpty() && nextOffset != null && !isLoading && loadError == null
}
