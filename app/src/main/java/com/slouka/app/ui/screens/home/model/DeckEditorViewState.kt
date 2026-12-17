package com.slouka.app.ui.screens.home.model

import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckLinkVisibility
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.ui.UiText
import com.slouka.app.ui.errors.ErrorViewState

internal data class DeckEditorViewState(
    val original: Deck? = null,
    val name: String = original?.name.orEmpty(),
    val visibility: DeckVisibility = original?.visibility ?: DeckVisibility.PRIVATE,
    val nameError: UiText? = null,
    val invalidAttempt: Int = 0,
    val requestError: ErrorViewState? = null,
    val isSubmitting: Boolean = false,
    val isClosing: Boolean = false,
    val isSaved: Boolean = false
) {
    val deckId: String?
        get() = this.original?.id

    val isEditing: Boolean
        get() = this.deckId != null

    val nameChange: String?
        get() = this.name.trim().takeUnless { it == this.original?.name }

    val visibilityChange: DeckLinkVisibility?
        get() = this.original?.let { deck ->
            DeckLinkVisibility.entries.firstOrNull { it.deckVisibility == this.visibility && deck.visibility != this.visibility }
        }

    val cooldown: ErrorViewState?
        get() = requestError?.takeIf(ErrorViewState::isWaiting)

    val canEdit: Boolean
        get() = !isSubmitting && !isClosing
}
