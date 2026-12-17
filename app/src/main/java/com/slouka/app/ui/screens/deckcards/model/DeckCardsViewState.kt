package com.slouka.app.ui.screens.deckcards.model

import com.slouka.app.decks.DeckCard
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.ui.views.dialogs.ItemDeletionViewState

internal data class DeckCardsViewState(
    val deckId: String? = null,
    val deckName: String = "",
    val cards: List<DeckCard> = emptyList(),
    val nextOffset: Long? = 0L,
    val isLoading: Boolean = false,
    val loadError: ErrorViewState? = null,
    val menuCardId: String? = null,
    val openedCard: DeckCardDetailsViewState? = null,
    val cardDeletion: ItemDeletionViewState? = null,
    val departingCardId: String? = null,
    val insertedCardId: String? = null
) {
    val canLoadMore: Boolean
        get() = cards.isNotEmpty() && nextOffset != null && !isLoading && loadError == null &&
            cardDeletion == null && departingCardId == null
}
