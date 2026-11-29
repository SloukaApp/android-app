package com.slouka.app.ui.screens.home.model

import com.slouka.app.decks.Deck
import com.slouka.app.ui.UiText

internal data class DecksViewState(
    val decks: List<Deck> = emptyList(),
    val nextOffset: Long? = 0L,
    val isLoading: Boolean = false,
    val loadError: UiText? = null,
    val isRefreshing: Boolean = false,
    val showsRefreshError: Boolean = false,
    val refreshErrorDeadlineMillis: Long? = null,
    val menuDeckId: String? = null,
    val editor: DeckEditorViewState? = null,
    val insertedDeckId: String? = null
) {
    val canRefresh: Boolean
        get() = !isLoading && !isRefreshing && menuDeckId == null && editor == null && insertedDeckId == null

    val canLoadMore: Boolean
        get() = canRefresh && decks.isNotEmpty() && nextOffset != null && loadError == null
}
