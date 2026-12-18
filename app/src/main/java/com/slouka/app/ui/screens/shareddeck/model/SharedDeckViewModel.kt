package com.slouka.app.ui.screens.shareddeck.model

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.slouka.app.R
import com.slouka.app.decks.DecksRepository
import com.slouka.app.decks.SharedDeckCard
import com.slouka.app.ui.UiText
import com.slouka.app.ui.errors.errorState
import com.slouka.app.ui.navigation.SharedDeckRoute
import com.slouka.app.ui.validation.deckNameError
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.HttpURLConnection.HTTP_CONFLICT
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

private const val SharedDeckPageSize = 30

@HiltViewModel
internal class SharedDeckViewModel @Inject constructor(
    private val repository: DecksRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val deckId = savedStateHandle.toRoute<SharedDeckRoute>().deckId
    private val mState = MutableStateFlow(SharedDeckViewState())
    private var cardDetailsJob: Job? = null
    val state = this.mState.asStateFlow()

    init {
        this.loadPage()
    }

    fun onEvent(event: SharedDeckViewEvent) {
        val current = this.state.value
        when (event) {
            SharedDeckViewEvent.LoadMore -> if (current.canLoadMore) this.loadPage()
            SharedDeckViewEvent.Retry -> if (current.loadError != null) this.loadPage()
            is SharedDeckViewEvent.CardOpened -> if (current.listEnabled) {
                current.cards.firstOrNull { it.id == event.id }?.let { this.loadCardDetails(it) }
            }
            SharedDeckViewEvent.RetryCardDetails -> {
                val opened = current.openedCard ?: return
                if (opened.loadError?.isWaiting == false && !opened.isClosing) this.loadCardDetails(opened.card)
            }
            SharedDeckViewEvent.DismissCardDetails -> {
                this.cardDetailsJob?.cancel()
                this.mState.update { it.copy(openedCard = it.openedCard?.copy(isClosing = true)) }
            }
            SharedDeckViewEvent.CardDetailsClosed -> if (current.openedCard?.isClosing == true) {
                this.mState.update { it.copy(openedCard = null) }
            }
            SharedDeckViewEvent.OpenCopy -> if (current.listEnabled && current.deck != null) {
                this.mState.update { it.copy(copyName = current.deck.name, nameError = null, copyError = null) }
            }
            SharedDeckViewEvent.DismissCopy -> if (!current.isCopying) {
                this.mState.update { it.copy(copyName = null, nameError = null, copyError = null) }
            }
            is SharedDeckViewEvent.CopyNameChanged -> if (!current.isCopying && current.copyName != null) {
                this.mState.update { it.copy(copyName = event.name, nameError = null, copyError = it.copyError?.takeIf { error -> error.isWaiting }) }
            }
            SharedDeckViewEvent.ConfirmCopy -> this.copyDeck()
        }
    }

    private fun loadCardDetails(card: SharedDeckCard) {
        this.mState.update { it.copy(openedCard = SharedDeckCardDetailsViewState(card)) }
        this.cardDetailsJob = this.viewModelScope.launch {
            val result = repository.getSharedCard(deckId, card.id)
            ensureActive()
            mState.update { state ->
                val opened = state.openedCard?.takeIf { it.card.id == card.id && !it.isClosing } ?: return@update state
                val updated = result.fold(
                    onSuccess = { opened.copy(card = it.card, meanings = it.meanings) },
                    onFailure = { opened.copy(loadError = it.errorState(R.string.deck_card_details_error)) }
                )
                state.copy(openedCard = updated)
            }
        }
    }

    private fun loadPage() {
        val current = this.state.value
        val offset = current.nextOffset ?: return
        if (current.isLoading || current.loadError?.isWaiting == true) return

        this.mState.update { it.copy(isLoading = true, loadError = null) }
        this.viewModelScope.launch {
            if (current.deck == null) {
                val deck = repository.getSharedDeck(deckId).getOrElse {
                    showLoadError(it)
                    return@launch
                }
                ensureActive()
                mState.update { it.copy(deck = deck) }
            }
            val page = repository.listSharedCards(deckId, SharedDeckPageSize, offset).getOrElse {
                showLoadError(it)
                return@launch
            }
            ensureActive()
            val next = page.offset + page.cards.size
            mState.update {
                it.copy(
                    cards = (it.cards + page.cards).distinctBy(SharedDeckCard::id),
                    totalCards = page.total,
                    nextOffset = next.takeIf { page.cards.isNotEmpty() && it > offset && it < page.total },
                    isLoading = false
                )
            }
        }
    }

    private fun showLoadError(error: Throwable) {
        val unavailable = (error as? HttpException)?.code() in listOf(HTTP_NOT_FOUND, HTTP_FORBIDDEN)
        val message = when ((error as? HttpException)?.code()) {
            HTTP_NOT_FOUND -> error.errorState(R.string.shared_deck_unavailable).copy(description = null)
            HTTP_FORBIDDEN -> error.errorState(R.string.shared_deck_verification_required).copy(description = null)
            else -> error.errorState(R.string.shared_deck_load_error)
        }
        if (unavailable) this.cardDetailsJob?.cancel()
        this.mState.update {
            if (unavailable) {
                it.copy(
                    deck = null, cards = emptyList(), totalCards = null, openedCard = null,
                    nextOffset = 0L, isLoading = false, loadError = message,
                    copyName = null, nameError = null, copyError = null
                )
            } else it.copy(isLoading = false, loadError = message)
        }
    }

    private fun copyDeck() {
        val current = this.state.value
        val name = current.copyName?.trim() ?: return
        if (current.isCopying || current.clonedDeck != null || current.deck == null || current.copyError?.isWaiting == true) return
        val error = deckNameError(name)
        if (error != null) {
            this.mState.update { it.copy(nameError = UiText.Resource(error), copyError = null) }
            return
        }

        this.mState.update { it.copy(isCopying = true, nameError = null, copyError = null) }
        this.viewModelScope.launch {
            val result = repository.cloneDeck(deckId, name)
            ensureActive()
            result.fold(
                onSuccess = { copy ->
                    mState.update { it.copy(clonedDeck = copy, copyName = null, isCopying = false) }
                },
                onFailure = { failure ->
                    when ((failure as? HttpException)?.code()) {
                        HTTP_CONFLICT -> mState.update {
                            it.copy(isCopying = false, nameError = UiText.Resource(R.string.shared_deck_name_conflict))
                        }
                        HTTP_NOT_FOUND, HTTP_FORBIDDEN -> {
                            showLoadError(failure)
                            mState.update { it.copy(isCopying = false) }
                        }
                        else -> mState.update {
                            it.copy(isCopying = false, copyError = failure.errorState(R.string.shared_deck_copy_error))
                        }
                    }
                }
            )
        }
    }

}
