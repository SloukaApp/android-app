package com.slouka.app.ui.screens.home.model

import com.slouka.app.decks.DeckLinkVisibility

internal sealed interface DecksViewEvent {
    data object Opened : DecksViewEvent
    data object LoadMore : DecksViewEvent
    data object Refresh : DecksViewEvent
    data object RefreshCardCounts : DecksViewEvent
    data object RetryLoading : DecksViewEvent
    data object OpenCreation : DecksViewEvent
    data class OpenMenu(val id: String) : DecksViewEvent
    data object DismissMenu : DecksViewEvent
    data object EditSelectedDeck : DecksViewEvent
    data object ShareSelectedDeck : DecksViewEvent
    data object RequestDeckDeletion : DecksViewEvent
    data object DismissDeckDeletion : DecksViewEvent
    data object ConfirmDeckDeletion : DecksViewEvent
    data class DeletionFinished(val id: String) : DecksViewEvent
    data class NameChanged(val name: String) : DecksViewEvent
    data class VisibilityChanged(val visibility: DeckLinkVisibility) : DecksViewEvent
    data object Save : DecksViewEvent
    data object DismissEditor : DecksViewEvent
    data object EditorClosed : DecksViewEvent
    data class InsertionFinished(val id: String) : DecksViewEvent
}
