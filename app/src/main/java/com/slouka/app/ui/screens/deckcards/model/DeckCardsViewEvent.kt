package com.slouka.app.ui.screens.deckcards.model

import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCardDetails

internal sealed interface DeckCardsViewEvent {
    data class Opened(val decks: List<Deck>, val complete: Boolean) : DeckCardsViewEvent
    data class DeckSelected(val id: String, val name: String) : DeckCardsViewEvent
    data class DeckDeleted(val id: String) : DeckCardsViewEvent
    data object LoadMore : DeckCardsViewEvent
    data object RetryLoading : DeckCardsViewEvent
    data class OpenCardMenu(val id: String) : DeckCardsViewEvent
    data object DismissCardMenu : DeckCardsViewEvent
    data class RequestCardDeletion(val id: String) : DeckCardsViewEvent
    data object DismissCardDeletion : DeckCardsViewEvent
    data object ConfirmCardDeletion : DeckCardsViewEvent
    data class DeletionFinished(val id: String) : DeckCardsViewEvent
    data class CardOpened(val id: String, val opensEditor: Boolean = false) : DeckCardsViewEvent
    data class CardSaved(val deckId: String, val details: DeckCardDetails, val isNewCard: Boolean) : DeckCardsViewEvent
    data class InsertionFinished(val id: String) : DeckCardsViewEvent
    data object RetryCardDetails : DeckCardsViewEvent
    data object ToggleLearningProgress : DeckCardsViewEvent
    data object DismissCardDetails : DeckCardsViewEvent
    data object CardDetailsClosed : DeckCardsViewEvent
}
