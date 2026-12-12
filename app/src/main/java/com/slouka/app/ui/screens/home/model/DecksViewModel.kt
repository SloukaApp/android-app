package com.slouka.app.ui.screens.home.model

import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckPage
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.decks.DecksRepository
import com.slouka.app.settings.AppSettingsRepository
import com.slouka.app.ui.UiText
import com.slouka.app.ui.animations.retainDepartingItem
import com.slouka.app.ui.validation.deckNameError
import com.slouka.app.ui.views.dialogs.ItemDeletionViewState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val DecksPageSize = 20
internal const val DeckRefreshErrorDurationMillis = 5_000L

@HiltViewModel
internal class DecksViewModel @Inject constructor(
    private val decksRepository: DecksRepository,
    private val settings: AppSettingsRepository
) : ViewModel() {
    private val mViewState = MutableStateFlow(DecksViewState())
    private val mEffects = Channel<DecksViewEffect>(Channel.BUFFERED)
    private var listJob: Job? = null
    private var refreshErrorJob: Job? = null
    private var deckToLocate: String? = null

    val state = this.mViewState.asStateFlow()
    val effects = this.mEffects.receiveAsFlow()

    init {
        this.viewModelScope.launch {
            decksRepository.observeDecks().collect { decks ->
                mViewState.update { state ->
                    val retained = if (decksRepository.accountId.value != null) {
                        state.departingDeckId ?: state.deckDeletion?.takeIf { it.isDeleting }?.id
                    } else null
                    state.copy(decks = decks.retainDepartingItem(state.decks, retained, Deck::id))
                }
            }
        }
    }

    fun onEvent(event: DecksViewEvent) {
        val current = this.state.value
        when (event) {
            DecksViewEvent.Opened -> if (current.nextOffset == 0L && current.loadError == null) this.loadPage()
            DecksViewEvent.LoadMore -> if (current.canLoadMore) this.loadPage()
            DecksViewEvent.Refresh -> if (current.canRefresh) this.refreshDecks(pullToRefresh = true)
            DecksViewEvent.RefreshCardCounts -> if (current.decks.isNotEmpty()) this.refreshDecks()
            DecksViewEvent.RetryLoading -> if (current.loadError != null) {
                if (this.deckToLocate != null) this.refreshDecks() else this.loadPage()
            }
            DecksViewEvent.OpenCreation -> if (current.editor == null && current.menuDeckId == null &&
                !current.isRefreshing && !current.hasDeletion
            ) {
                this.mViewState.update { it.copy(editor = DeckEditorViewState()) }
            }
            is DecksViewEvent.OpenMenu -> if (current.editor == null && current.menuDeckId == null &&
                !current.isRefreshing && !current.hasDeletion && current.insertedDeckId == null && current.decks.any { it.id == event.id }
            ) {
                this.mViewState.update { it.copy(menuDeckId = event.id) }
            }
            DecksViewEvent.DismissMenu -> this.mViewState.update { it.copy(menuDeckId = null) }
            DecksViewEvent.EditSelectedDeck -> current.decks.firstOrNull { it.id == current.menuDeckId }?.let { deck ->
                this.mViewState.update {
                    it.copy(menuDeckId = null, editor = DeckEditorViewState(original = deck))
                }
            }
            DecksViewEvent.ShareSelectedDeck -> current.decks.firstOrNull {
                it.id == current.menuDeckId && it.visibility == DeckVisibility.BY_LINK
            }?.let { deck ->
                this.mViewState.update { it.copy(menuDeckId = null) }
                this.mEffects.trySend(DecksViewEffect.ShareDeck(deck.id, deck.name))
            }
            DecksViewEvent.RequestDeckDeletion -> current.decks.firstOrNull { it.id == current.menuDeckId }?.let { deck ->
                this.mViewState.update { it.copy(menuDeckId = null, deckDeletion = ItemDeletionViewState(deck.id, deck.name)) }
            }
            DecksViewEvent.DismissDeckDeletion -> if (current.deckDeletion?.isDeleting == false) {
                this.mViewState.update { it.copy(deckDeletion = null) }
            }
            DecksViewEvent.ConfirmDeckDeletion -> this.deleteDeck()
            is DecksViewEvent.DeletionFinished -> this.finishDeckDeletion(event.id)
            is DecksViewEvent.NameChanged -> this.editDraft {
                it.copy(name = event.name, nameError = null, requestError = null)
            }
            is DecksViewEvent.VisibilityChanged -> if (current.editor?.isEditing == true) this.editDraft {
                it.copy(visibility = event.visibility.deckVisibility, requestError = null)
            }
            DecksViewEvent.Save -> this.saveDeck()
            DecksViewEvent.DismissEditor -> this.editDraft { it.copy(isClosing = true) }
            DecksViewEvent.EditorClosed -> if (current.editor?.isClosing == true) {
                this.mViewState.update { it.copy(editor = null) }
            }
            is DecksViewEvent.InsertionFinished -> if (current.insertedDeckId == event.id) {
                this.mViewState.update { it.copy(insertedDeckId = null) }
            }
        }
    }

    private fun deleteDeck() {
        val deletion = this.state.value.deckDeletion?.takeUnless { it.isDeleting } ?: return
        this.listJob?.cancel()
        this.mViewState.update { it.copy(isLoading = false, deckDeletion = deletion.copy(isDeleting = true, error = null)) }
        this.viewModelScope.launch {
            val result = decksRepository.deleteDeck(deletion.id)
            ensureActive()
            if (result.isSuccess) {
                settings.forgetCardDeck(deletion.id)
                if (deckToLocate == deletion.id) deckToLocate = null
                mViewState.update {
                    it.copy(
                        deckDeletion = null,
                        departingDeckId = deletion.id,
                        nextOffset = it.nextOffset?.let { offset ->
                            if (result.getOrNull()?.let { position -> position < offset } == true) offset - 1 else offset
                        }
                    )
                }
            } else {
                mViewState.update {
                    it.copy(deckDeletion = deletion.copy(error = UiText.Resource(R.string.decks_delete_error)))
                }
                if (deckToLocate != null) refreshDecks()
            }
        }
    }

    private fun finishDeckDeletion(id: String) {
        val current = this.state.value
        if (current.departingDeckId != id) return

        val decks = current.decks.filterNot { it.id == id }
        this.mViewState.value = current.copy(decks = decks, departingDeckId = null)
        this.mEffects.trySend(DecksViewEffect.DeckDeleted(id))
        if (this.deckToLocate != null) this.refreshDecks()
        else if (current.nextOffset == 0L) this.loadPage()
    }

    private fun editDraft(edit: (DeckEditorViewState) -> DeckEditorViewState) {
        val draft = this.state.value.editor?.takeIf { it.canEdit } ?: return
        this.mViewState.update { it.copy(editor = edit(draft)) }
    }

    private fun saveDeck() {
        val current = this.state.value
        val draft = current.editor?.takeIf { it.canEdit } ?: return
        val name = draft.nameChange
        val visibility = draft.visibilityChange
        val nameError = name?.let(::deckNameError)
        if (nameError != null) {
            this.editDraft {
                it.copy(
                    nameError = UiText.Resource(nameError),
                    requestError = null,
                    invalidAttempt = it.invalidAttempt + 1
                )
            }
            return
        }

        val original = current.decks.firstOrNull { it.id == draft.deckId }
        if (draft.isEditing && original == null) {
            this.editDraft { it.copy(requestError = UiText.Resource(R.string.decks_error_update)) }
            return
        }
        if (original != null && name == null && visibility == null) {
            this.editDraft { it.copy(isClosing = true) }
            return
        }

        this.editDraft { it.copy(isSubmitting = true, nameError = null, requestError = null) }
        this.viewModelScope.launch {
            val result = if (original == null) {
                decksRepository.createDeck(checkNotNull(name))
            } else {
                decksRepository.updateDeck(original, name, visibility)
            }
            result.fold(
                onSuccess = { deck ->
                    val savedDraft = draft.copy(
                        name = deck.name,
                        visibility = deck.visibility,
                        nameError = null,
                        requestError = null,
                        isClosing = true,
                        isSaved = true
                    )
                    if (original == null) {
                        deckToLocate = deck.id
                        mViewState.update { it.copy(editor = savedDraft, insertedDeckId = deck.id) }
                        refreshDecks()
                    } else {
                        mViewState.update { it.copy(editor = savedDraft) }
                    }
                },
                onFailure = {
                    val message = if (draft.isEditing) R.string.decks_error_update else R.string.decks_error_create
                    mViewState.update {
                        it.copy(editor = draft.copy(nameError = null, requestError = UiText.Resource(message)))
                    }
                }
            )
        }
    }

    private fun loadPage() {
        val current = this.state.value
        val offset = current.nextOffset ?: return
        if (current.isLoading || current.isRefreshing || current.hasDeletion) return

        this.mViewState.value = current.copy(isLoading = true, loadError = null)
        this.listJob = this.viewModelScope.launch {
            val result = decksRepository.listDecks(limit = DecksPageSize, offset = offset, refreshCached = true)
            ensureActive()
            result.fold(
                onSuccess = { page ->
                    mViewState.update {
                        it.copy(
                            nextOffset = page.nextOffsetAfter(offset),
                            isLoading = false
                        )
                    }
                },
                onFailure = { showListError(R.string.decks_error_load) }
            )
        }
    }

    private fun refreshDecks(pullToRefresh: Boolean = false) {
        val current = this.state.value
        if (current.departingDeckId != null || current.deckDeletion?.isDeleting == true) return
        val createdId = this.deckToLocate
        this.listJob?.cancel()
        this.refreshErrorJob?.cancel()
        this.mViewState.update {
            it.copy(
                isLoading = !pullToRefresh,
                isRefreshing = pullToRefresh,
                loadError = if (pullToRefresh) it.loadError else null,
                showsRefreshError = false
            )
        }
        this.listJob = this.viewModelScope.launch {
            val result = decksRepository.listDecks(limit = DecksPageSize, offset = 0L, refreshCached = true)
            ensureActive()
            val page = result.getOrElse {
                if (pullToRefresh) {
                    showRefreshError()
                } else {
                    showListError(if (createdId != null) R.string.decks_error_refresh_after_create else R.string.decks_error_refresh)
                }
                return@launch
            }
            deckToLocate = null
            mViewState.update {
                it.copy(
                    nextOffset = page.nextOffsetAfter(0L),
                    isLoading = false,
                    isRefreshing = false,
                    loadError = null
                )
            }
        }
    }

    private fun showListError(@StringRes message: Int) {
        this.mViewState.update { it.copy(isLoading = false, loadError = UiText.Resource(message)) }
    }

    private fun showRefreshError() {
        val deadline = if (this.state.value.decks.isEmpty()) null else
            SystemClock.uptimeMillis() + DeckRefreshErrorDurationMillis
        this.mViewState.update {
            it.copy(isRefreshing = false, showsRefreshError = true, refreshErrorDeadlineMillis = deadline)
        }
        if (deadline != null) {
            this.refreshErrorJob = this.viewModelScope.launch {
                delay((deadline - SystemClock.uptimeMillis()).coerceAtLeast(0L))
                mViewState.update { it.copy(showsRefreshError = false) }
            }
        }
    }

    private fun DeckPage.nextOffsetAfter(requestedOffset: Long): Long? = (this.offset + this.decks.size).takeIf {
        this.decks.isNotEmpty() && it > requestedOffset && it < this.total
    }
}
