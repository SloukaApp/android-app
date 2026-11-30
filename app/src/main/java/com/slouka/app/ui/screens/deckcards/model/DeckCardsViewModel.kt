package com.slouka.app.ui.screens.deckcards.model

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCard
import com.slouka.app.decks.DecksRepository
import com.slouka.app.ui.UiText
import com.slouka.app.ui.views.dialogs.ItemDeletionViewState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val DeckCardsPageSize = 20
private const val SelectedDeckIdKey = "deck_cards_selected_id"
private const val SelectedDeckNameKey = "deck_cards_selected_name"

@HiltViewModel
internal class DeckCardsViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val decksRepository: DecksRepository
) : ViewModel() {
    private val mViewState = MutableStateFlow(
        DeckCardsViewState(
            deckId = savedStateHandle[SelectedDeckIdKey],
            deckName = savedStateHandle.get<String>(SelectedDeckNameKey).orEmpty()
        )
    )
    private var loadJob: Job? = null
    private var cardDetailsJob: Job? = null
    private var cardToLocate: String? = null
    private val mEffects = Channel<DeckCardsViewEffect>(Channel.BUFFERED)

    val state = this.mViewState.asStateFlow()
    val effects = this.mEffects.receiveAsFlow()

    fun onEvent(event: DeckCardsViewEvent) {
        val current = this.state.value
        when (event) {
            is DeckCardsViewEvent.Opened -> this.openSelectedDeck(event.decks)
            is DeckCardsViewEvent.DeckSelected -> this.selectDeck(event.id, event.name)
            is DeckCardsViewEvent.DeckDeleted -> if (event.id == current.deckId) this.selectDeck(null)
            DeckCardsViewEvent.LoadMore -> if (current.canLoadMore) this.loadPage()
            DeckCardsViewEvent.RetryLoading -> if (current.loadError != null) this.loadPage()
            is DeckCardsViewEvent.OpenCardMenu -> if (current.openedCard == null && current.menuCardId == null &&
                current.cardDeletion == null && current.departingCardId == null &&
                current.cards.any { it.id == event.id }
            ) {
                this.mViewState.update { it.copy(menuCardId = event.id) }
            }
            DeckCardsViewEvent.DismissCardMenu -> this.mViewState.update { it.copy(menuCardId = null) }
            is DeckCardsViewEvent.RequestCardDeletion -> if (current.menuCardId == event.id && current.cardDeletion == null) {
                current.cards.firstOrNull { it.id == event.id }?.let { card ->
                    this.mViewState.update { it.copy(menuCardId = null, cardDeletion = ItemDeletionViewState(card.id, card.word)) }
                }
            }
            DeckCardsViewEvent.DismissCardDeletion -> if (current.cardDeletion?.isDeleting == false) {
                this.mViewState.update { it.copy(cardDeletion = null) }
            }
            DeckCardsViewEvent.ConfirmCardDeletion -> this.deleteCard()
            is DeckCardsViewEvent.DeletionFinished -> this.finishCardDeletion(event.id)
            is DeckCardsViewEvent.CardOpened -> if (current.openedCard == null && current.cardDeletion == null &&
                current.departingCardId == null
            ) {
                current.cards.firstOrNull { it.id == event.id }?.let { card ->
                    this.mViewState.update {
                        it.copy(menuCardId = null, openedCard = DeckCardDetailsViewState(card, opensEditor = event.opensEditor))
                    }
                    this.loadCardDetails()
                }
            }
            is DeckCardsViewEvent.CardSaved -> if (event.deckId == current.deckId) {
                val card = event.details.card
                this.mViewState.update { state ->
                    state.copy(
                        cards = state.cards.map { if (it.id == card.id) card else it },
                        openedCard = state.openedCard?.let { opened ->
                            if (opened.card.id == card.id) opened.copy(card = card, details = event.details, loadError = null)
                            else opened
                        }
                    )
                }
                if (event.isNewCard) {
                    this.cardToLocate = card.id
                    this.loadJob?.cancel()
                    this.mViewState.update { it.copy(isLoading = false, insertedCardId = null) }
                    this.loadPage()
                }
            }
            is DeckCardsViewEvent.InsertionFinished -> if (current.insertedCardId == event.id) {
                this.mViewState.update { it.copy(insertedCardId = null) }
            }
            DeckCardsViewEvent.RetryCardDetails -> if (current.openedCard?.loadError != null) this.loadCardDetails()
            DeckCardsViewEvent.DismissCardDetails -> {
                this.cardDetailsJob?.cancel()
                this.mViewState.update { it.copy(openedCard = it.openedCard?.copy(isClosing = true)) }
            }
            DeckCardsViewEvent.CardDetailsClosed -> {
                this.cardDetailsJob?.cancel()
                this.mViewState.update { it.copy(openedCard = null) }
            }
        }
    }

    private fun deleteCard() {
        val current = this.state.value
        val deckId = current.deckId ?: return
        val deletion = current.cardDeletion?.takeUnless { it.isDeleting } ?: return
        this.loadJob?.cancel()
        this.mViewState.update { it.copy(isLoading = false, cardDeletion = deletion.copy(isDeleting = true, error = null)) }
        this.viewModelScope.launch {
            val result = decksRepository.deleteCard(deckId, deletion.id)
            ensureActive()
            if (result.isSuccess) {
                mViewState.update { state ->
                    if (state.deckId == deckId && state.cardDeletion?.id == deletion.id) {
                        state.copy(cardDeletion = null, departingCardId = deletion.id)
                    } else state
                }
                mEffects.send(DeckCardsViewEffect.CARD_DELETED)
            } else {
                mViewState.update { state ->
                    val active = state.cardDeletion?.takeIf { state.deckId == deckId && it.id == deletion.id }
                        ?: return@update state
                    state.copy(cardDeletion = active.copy(isDeleting = false, error = UiText.Resource(R.string.deck_card_delete_error)))
                }
                if (state.value.deckId == deckId && cardToLocate != null) loadPage()
            }
        }
    }

    private fun finishCardDeletion(id: String) {
        val current = this.state.value
        if (current.departingCardId != id) return

        val cards = current.cards.filterNot { it.id == id }
        // The remaining items shift by one in the server's offset-based list.
        val nextOffset = if (cards.size == current.cards.size) current.nextOffset
        else current.nextOffset?.let { (it - 1).coerceAtLeast(0L) }
        this.mViewState.value = current.copy(cards = cards, nextOffset = nextOffset, departingCardId = null)
        if (this.cardToLocate != null || nextOffset == 0L) this.loadPage()
    }

    private fun openSelectedDeck(decks: List<Deck>) {
        val current = this.state.value
        val deck = if (current.deckId == null) decks.firstOrNull() else decks.firstOrNull { it.id == current.deckId }
        if (deck != null) this.selectDeck(deck.id, deck.name)
        else if (current.nextOffset == 0L && current.loadError == null) this.loadPage()
    }

    private fun selectDeck(id: String?, name: String = "") {
        val current = this.state.value
        if (current.deckId != id) {
            this.loadJob?.cancel()
            this.cardDetailsJob?.cancel()
            this.cardToLocate = null
            this.savedStateHandle[SelectedDeckIdKey] = id
            this.savedStateHandle[SelectedDeckNameKey] = name
            this.mViewState.value = DeckCardsViewState(deckId = id, deckName = name)
        } else if (current.deckName != name) {
            this.savedStateHandle[SelectedDeckNameKey] = name
            this.mViewState.update { it.copy(deckName = name) }
        }
        val selected = this.state.value
        if (selected.nextOffset == 0L && selected.loadError == null) this.loadPage()
    }

    private fun loadCardDetails() {
        val current = this.state.value
        val deckId = current.deckId ?: return
        val opened = current.openedCard?.takeUnless { it.isClosing } ?: return
        this.mViewState.update { it.copy(openedCard = opened.copy(loadError = null)) }
        this.cardDetailsJob = this.viewModelScope.launch {
            val result = decksRepository.getCard(deckId, opened.card.id)
            ensureActive()
            mViewState.update { state ->
                val active = state.openedCard?.takeIf { it.card.id == opened.card.id && !it.isClosing }
                    ?: return@update state
                val details = result.fold(
                    onSuccess = { active.copy(details = it) },
                    onFailure = { active.copy(loadError = UiText.Resource(R.string.deck_card_details_error)) }
                )
                state.copy(openedCard = details)
            }
        }
    }

    private fun loadPage() {
        val current = this.state.value
        val deckId = current.deckId ?: return
        val createdId = this.cardToLocate
        val offset = if (createdId != null) 0L else current.nextOffset ?: return
        if (current.isLoading || current.cardDeletion?.isDeleting == true || current.departingCardId != null) return
        val loadedCount = if (createdId == null) 0
        else current.cards.size + if (current.nextOffset == null) 1 else 0

        this.mViewState.value = current.copy(isLoading = true, loadError = null)
        this.loadJob = this.viewModelScope.launch {
            val loadedCards = mutableListOf<DeckCard>()
            var nextOffset: Long? = offset
            do {
                val requestedOffset = nextOffset ?: break
                val result = decksRepository.listCards(deckId, limit = DeckCardsPageSize, offset = requestedOffset)
                ensureActive()
                val page = result.getOrElse {
                    mViewState.update {
                        it.copy(isLoading = false, loadError = UiText.Resource(R.string.deck_cards_error_load))
                    }
                    return@launch
                }
                loadedCards += page.cards
                nextOffset = (page.offset + page.cards.size).takeIf {
                    page.cards.isNotEmpty() && it > requestedOffset && it < page.total
                }
            } while (nextOffset != null && loadedCards.size < loadedCount)

            cardToLocate = null
            mViewState.update { state ->
                val cards = (if (offset == 0L) loadedCards else state.cards + loadedCards).distinctBy { it.id }
                val insertedCardId = if (createdId == null) state.insertedCardId else createdId.takeIf { id -> cards.any { it.id == id } }
                state.copy(
                    cards = cards,
                    nextOffset = nextOffset,
                    isLoading = false,
                    insertedCardId = insertedCardId
                )
            }
        }
    }
}
