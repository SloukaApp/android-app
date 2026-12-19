package com.slouka.app.ui.screens.deckcards.model

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.decks.DeckCard
import com.slouka.app.decks.DecksRepository
import com.slouka.app.ui.animations.retainDepartingItem
import com.slouka.app.ui.errors.errorState
import com.slouka.app.ui.views.dialogs.ItemDeletionViewState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    private var cardsObservation: Job? = null
    private var cardDetailsJob: Job? = null
    private var cardDetailsObservation: Job? = null
    private var cardToLocate: String? = null
    private val mEffects = Channel<DeckCardsViewEffect>(Channel.BUFFERED)

    val state = this.mViewState.asStateFlow()
    val effects = this.mEffects.receiveAsFlow()

    init {
        this.state.value.deckId?.let(this::observeCards)
    }

    fun onEvent(event: DeckCardsViewEvent) {
        val current = this.state.value
        when (event) {
            is DeckCardsViewEvent.Opened -> this.openSelectedDeck(event)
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
                    current.deckId?.let { this.observeCardDetails(it, card.id) }
                    this.loadCardDetails()
                }
            }
            is DeckCardsViewEvent.CardSaved -> if (event.deckId == current.deckId) {
                if (event.isNewCard) {
                    this.cardToLocate = event.details.card.id
                    this.loadJob?.cancel()
                    this.mViewState.update { it.copy(isLoading = false, insertedCardId = event.details.card.id) }
                    this.loadPage()
                }
            }
            is DeckCardsViewEvent.InsertionFinished -> if (current.insertedCardId == event.id) {
                this.mViewState.update { it.copy(insertedCardId = null) }
            }
            DeckCardsViewEvent.RetryCardDetails -> if (current.openedCard?.loadError != null) this.loadCardDetails()
            DeckCardsViewEvent.ToggleLearningProgress -> this.mViewState.update { state ->
                val opened = state.openedCard ?: return@update state
                if (opened.isClosing || opened.opensEditor || opened.progress == null) return@update state
                state.copy(openedCard = opened.copy(isProgressExpanded = !opened.isProgressExpanded))
            }
            DeckCardsViewEvent.DismissCardDetails -> {
                this.cardDetailsJob?.cancel()
                this.cardDetailsObservation?.cancel()
                this.mViewState.update { it.copy(openedCard = it.openedCard?.copy(isClosing = true)) }
            }
            DeckCardsViewEvent.CardDetailsClosed -> {
                this.cardDetailsJob?.cancel()
                this.cardDetailsObservation?.cancel()
                this.mViewState.update { it.copy(openedCard = null) }
            }
        }
    }

    private fun deleteCard() {
        val current = this.state.value
        val deckId = current.deckId ?: return
        val deletion = current.cardDeletion?.takeUnless { it.isDeleting || it.error?.isWaiting == true } ?: return
        this.loadJob?.cancel()
        this.mViewState.update { it.copy(isLoading = false, cardDeletion = deletion.copy(isDeleting = true, error = null)) }
        this.viewModelScope.launch {
            val result = decksRepository.deleteCard(deckId, deletion.id)
            ensureActive()
            val failure = result.exceptionOrNull()
            if (failure == null) {
                mViewState.update { state ->
                    if (state.deckId == deckId && state.cardDeletion?.id == deletion.id) {
                        state.copy(
                            cardDeletion = null,
                            departingCardId = deletion.id,
                            nextOffset = state.nextOffset?.let { offset ->
                                if (result.getOrNull()?.let { position -> position < offset } == true) offset - 1 else offset
                            }
                        )
                    } else state
                }
                mEffects.send(DeckCardsViewEffect.CARD_DELETED)
            } else {
                val error = failure.errorState(R.string.deck_card_delete_error)
                mViewState.update { state ->
                    val active = state.cardDeletion?.takeIf { state.deckId == deckId && it.id == deletion.id }
                        ?: return@update state
                    state.copy(cardDeletion = active.copy(isDeleting = false, error = error))
                }
                if (state.value.deckId == deckId && cardToLocate != null) loadPage()
            }
        }
    }

    private fun finishCardDeletion(id: String) {
        val current = this.state.value
        if (current.departingCardId != id) return

        val cards = current.cards.filterNot { it.id == id }
        this.mViewState.value = current.copy(cards = cards, departingCardId = null)
        if (this.cardToLocate != null || current.nextOffset == 0L) this.loadPage()
    }

    private fun openSelectedDeck(event: DeckCardsViewEvent.Opened) {
        val current = this.state.value
        val deck = current.selectedDeck(event.decks, event.complete)
        when {
            deck != null -> this.selectDeck(deck.id, deck.name)
            event.complete -> this.selectDeck(null)
            current.nextOffset == 0L && current.loadError == null -> this.loadPage()
        }
    }

    private fun selectDeck(id: String?, name: String = "") {
        val current = this.state.value
        if (current.deckId != id) {
            this.loadJob?.cancel()
            this.cardDetailsJob?.cancel()
            this.cardsObservation?.cancel()
            this.cardDetailsObservation?.cancel()
            this.cardToLocate = null
            this.savedStateHandle[SelectedDeckIdKey] = id
            this.savedStateHandle[SelectedDeckNameKey] = name
            this.mViewState.value = DeckCardsViewState(deckId = id, deckName = name)
            id?.let(this::observeCards)
        } else if (current.deckName != name) {
            this.savedStateHandle[SelectedDeckNameKey] = name
            this.mViewState.update { it.copy(deckName = name) }
        }
        val selected = this.state.value
        if (selected.nextOffset == 0L && selected.loadError == null) this.loadPage()
    }

    private fun observeCards(deckId: String) {
        this.cardsObservation = this.viewModelScope.launch {
            decksRepository.observeCards(deckId).collect { cards ->
                mViewState.update { state ->
                    if (state.deckId != deckId) return@update state
                    val retained = if (decksRepository.accountId.value != null) {
                        state.departingCardId ?: state.cardDeletion?.takeIf { it.isDeleting }?.id
                    } else null
                    state.copy(cards = cards.retainDepartingItem(state.cards, retained, DeckCard::id))
                }
            }
        }
    }

    private fun observeCardDetails(deckId: String, cardId: String) {
        this.cardDetailsObservation = this.viewModelScope.launch {
            decksRepository.observeCardDetails(deckId, cardId).collect { details ->
                mViewState.update { state ->
                    val opened = state.openedCard?.takeIf { state.deckId == deckId && it.card.id == cardId && !it.isClosing }
                        ?: return@update state
                    state.copy(openedCard = opened.copy(
                        card = details?.card ?: opened.card,
                        details = details,
                        loadError = opened.loadError.takeIf { details == null }
                    ))
                }
            }
        }
    }

    private fun loadCardDetails() {
        val current = this.state.value
        val deckId = current.deckId ?: return
        val opened = current.openedCard?.takeUnless { it.isClosing || it.loadError?.isWaiting == true } ?: return
        this.mViewState.update { it.copy(openedCard = opened.copy(loadError = null)) }
        this.cardDetailsJob = this.viewModelScope.launch {
            val result = decksRepository.refreshCardDetails(deckId, opened.card.id)
            ensureActive()
            result.onFailure { failure ->
                val error = failure.errorState(R.string.deck_card_details_error)
                mViewState.update { state ->
                    val active = state.openedCard?.takeIf { it.card.id == opened.card.id && !it.isClosing && it.details == null }
                        ?: return@update state
                    state.copy(openedCard = active.copy(loadError = error))
                }
            }
        }
    }

    private fun loadPage() {
        val current = this.state.value
        val deckId = current.deckId ?: return
        val createdId = this.cardToLocate
        val offset = if (createdId != null) 0L else current.nextOffset ?: return
        if (current.isLoading || current.cardDeletion?.isDeleting == true || current.departingCardId != null ||
            current.loadError?.isWaiting == true
        ) return
        this.mViewState.value = current.copy(isLoading = true, loadError = null)
        this.loadJob = this.viewModelScope.launch {
            val result = decksRepository.listCards(deckId, limit = DeckCardsPageSize, offset = offset, refreshCached = true)
            ensureActive()
            val page = result.getOrElse { failure ->
                val error = failure.errorState(R.string.deck_cards_error_load)
                mViewState.update { it.copy(isLoading = false, loadError = error) }
                return@launch
            }
            // Room publishes the saved rows independently of the HTTP response.
            if (offset == 0L && page.cards.isNotEmpty()) {
                state.first { it.deckId != deckId || it.cards.isNotEmpty() }
            }
            val nextOffset = (page.offset + page.cards.size).takeIf {
                page.cards.isNotEmpty() && it > offset && it < page.total
            }
            cardToLocate = null
            mViewState.update { it.copy(nextOffset = nextOffset, isLoading = false) }
        }
    }
}
