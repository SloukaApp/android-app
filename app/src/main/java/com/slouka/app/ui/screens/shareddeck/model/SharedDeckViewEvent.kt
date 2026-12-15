package com.slouka.app.ui.screens.shareddeck.model

internal sealed interface SharedDeckViewEvent {
    data object LoadMore : SharedDeckViewEvent
    data object Retry : SharedDeckViewEvent
    data class CardOpened(val id: String) : SharedDeckViewEvent
    data object RetryCardDetails : SharedDeckViewEvent
    data object DismissCardDetails : SharedDeckViewEvent
    data object CardDetailsClosed : SharedDeckViewEvent
    data object OpenCopy : SharedDeckViewEvent
    data object DismissCopy : SharedDeckViewEvent
    data class CopyNameChanged(val name: String) : SharedDeckViewEvent
    data object ConfirmCopy : SharedDeckViewEvent
}
