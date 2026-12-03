package com.slouka.app.ui.screens.home.model

import com.slouka.app.ui.UiText

internal data class DeckEditorViewState(
    val deckId: String? = null,
    val name: String = "",
    val nameError: UiText? = null,
    val invalidAttempt: Int = 0,
    val requestError: UiText? = null,
    val isSubmitting: Boolean = false,
    val isClosing: Boolean = false,
    val isSaved: Boolean = false
) {
    val isEditing: Boolean
        get() = deckId != null

    val canEdit: Boolean
        get() = !isSubmitting && !isClosing
}
