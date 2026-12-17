package com.slouka.app.ui.screens.home.model

import com.slouka.app.decks.Deck
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.ui.views.dialogs.ItemDeletionViewState

internal data class DecksViewState(
    val decks: List<Deck> = emptyList(),
    val nextOffset: Long? = 0L,
    val isLoading: Boolean = false,
    val pageError: ErrorViewState? = null,
    val isRefreshing: Boolean = false,
    val refreshError: ErrorViewState? = null,
    val refreshErrorDeadlineMillis: Long? = null,
    val menuDeckId: String? = null,
    val editor: DeckEditorViewState? = null,
    val insertedDeckId: String? = null,
    val deckDeletion: ItemDeletionViewState? = null,
    val departingDeckId: String? = null
) {
    val failure: ErrorViewState?
        get() = refreshError ?: pageError

    val bannerError: ErrorViewState?
        get() = refreshError ?: pageError?.takeIf { nextOffset == 0L }

    val hasDeletion: Boolean
        get() = deckDeletion != null || departingDeckId != null

    val canRefresh: Boolean
        get() = !isLoading && !isRefreshing && menuDeckId == null && editor == null && insertedDeckId == null && !hasDeletion

    val canLoadMore: Boolean
        get() = canRefresh && decks.isNotEmpty() && nextOffset != null && failure == null
}
