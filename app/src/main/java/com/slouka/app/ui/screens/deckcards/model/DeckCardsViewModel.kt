package com.slouka.app.ui.screens.deckcards.model

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DecksRepository
import com.slouka.app.ui.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    val state = this.mViewState.asStateFlow()

    fun onEvent(event: DeckCardsViewEvent) {
        val current = this.state.value
        when (event) {
            is DeckCardsViewEvent.Opened -> this.openSelectedDeck(event.decks)
            is DeckCardsViewEvent.DeckSelected -> this.selectDeck(event.id, event.name)
            DeckCardsViewEvent.LoadMore -> if (current.canLoadMore) this.loadPage()
            DeckCardsViewEvent.RetryLoading -> if (current.loadError != null) this.loadPage()
            is DeckCardsViewEvent.OpenCardMenu -> if (current.openedCard == null && current.menuCardId == null &&
                current.cards.any { it.id == event.id }
            ) {
                this.mViewState.update { it.copy(menuCardId = event.id) }
            }
            DeckCardsViewEvent.DismissCardMenu -> this.mViewState.update { it.copy(menuCardId = null) }
            is DeckCardsViewEvent.CardOpened -> if (current.openedCard == null) {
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
                    this.loadJob?.cancel()
                    this.mViewState.update { it.copy(nextOffset = 0L, isLoading = false, loadError = null) }
                    this.loadPage()
                }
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

    private fun openSelectedDeck(decks: List<Deck>) {
        val current = this.state.value
        val deck = if (current.deckId == null) decks.firstOrNull() else decks.firstOrNull { it.id == current.deckId }
        if (deck != null) this.selectDeck(deck.id, deck.name)
        else if (current.nextOffset == 0L && current.loadError == null) this.loadPage()
    }

    private fun selectDeck(id: String, name: String) {
        val current = this.state.value
        if (current.deckId != id) {
            this.loadJob?.cancel()
            this.cardDetailsJob?.cancel()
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
        val offset = current.nextOffset ?: return
        if (current.isLoading) return

        this.mViewState.value = current.copy(isLoading = true, loadError = null)
        this.loadJob = this.viewModelScope.launch {
            val result = decksRepository.listCards(deckId, limit = DeckCardsPageSize, offset = offset)
            ensureActive()
            result.fold(
                onSuccess = { page ->
                    val nextOffset = (page.offset + page.cards.size).takeIf {
                        page.cards.isNotEmpty() && it > offset && it < page.total
                    }
                    mViewState.update {
                        it.copy(
                            cards = if (offset == 0L) page.cards else (it.cards + page.cards).distinctBy { card -> card.id },
                            nextOffset = nextOffset,
                            isLoading = false
                        )
                    }
                },
                onFailure = {
                    mViewState.update {
                        it.copy(isLoading = false, loadError = UiText.Resource(R.string.deck_cards_error_load))
                    }
                }
            )
        }
    }
}
