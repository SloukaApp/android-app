package com.slouka.app.ui.screens.home.model

import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckPage
import com.slouka.app.decks.DecksRepository
import com.slouka.app.settings.AppSettingsRepository
import com.slouka.app.ui.UiText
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
private const val MaxDeckNameLength = 100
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
    private var loadedPageCount = 0
    private var deckToLocate: String? = null

    val state = this.mViewState.asStateFlow()
    val effects = this.mEffects.receiveAsFlow()

    fun onEvent(event: DecksViewEvent) {
        val current = this.state.value
        when (event) {
            DecksViewEvent.Opened -> if (current.nextOffset == 0L && current.loadError == null) this.loadPage()
            DecksViewEvent.LoadMore -> if (current.canLoadMore) this.loadPage()
            DecksViewEvent.Refresh -> if (current.canRefresh) this.refreshDecks(pullToRefresh = true)
            DecksViewEvent.RefreshCardCounts -> if (current.decks.isNotEmpty()) this.refreshDecks(preserveLoadedPages = true)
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
                    it.copy(menuDeckId = null, editor = DeckEditorViewState(deckId = deck.id, name = deck.name))
                }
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
                mViewState.update { it.copy(deckDeletion = null, departingDeckId = deletion.id) }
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
        // The remaining decks shift in the server's offset-based list.
        val nextOffset = if (decks.size == current.decks.size) current.nextOffset
        else current.nextOffset?.let { (it - 1).coerceAtLeast(0L) }
        this.mViewState.value = current.copy(decks = decks, nextOffset = nextOffset, departingDeckId = null)
        this.mEffects.trySend(DecksViewEffect.DeckDeleted(id))
        if (this.deckToLocate != null) this.refreshDecks()
        else if (nextOffset == 0L) this.loadPage()
    }

    private fun editDraft(edit: (DeckEditorViewState) -> DeckEditorViewState) {
        val draft = this.state.value.editor?.takeIf { it.canEdit } ?: return
        this.mViewState.update { it.copy(editor = edit(draft)) }
    }

    private fun saveDeck() {
        val current = this.state.value
        val draft = current.editor?.takeIf { it.canEdit } ?: return
        val name = draft.name.trim()
        val nameError = when {
            name.isEmpty() -> R.string.decks_name_required
            Character.codePointCount(name, 0, name.length) > MaxDeckNameLength -> R.string.decks_name_too_long
            '\u0000' in name -> R.string.decks_name_invalid
            else -> null
        }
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
        if (original?.name == name) {
            this.editDraft { it.copy(isClosing = true) }
            return
        }

        this.editDraft { it.copy(isSubmitting = true, nameError = null, requestError = null) }
        this.viewModelScope.launch {
            val result = if (original == null) {
                decksRepository.createDeck(name)
            } else {
                decksRepository.renameDeck(original, name)
            }
            result.fold(
                onSuccess = { deck ->
                    val savedDraft = draft.copy(
                        name = deck.name,
                        nameError = null,
                        requestError = null,
                        isClosing = true,
                        isSaved = true
                    )
                    if (original == null) {
                        deckToLocate = deck.id
                        mViewState.update { it.copy(editor = savedDraft, insertedDeckId = null) }
                        refreshDecks()
                    } else {
                        mViewState.update { state ->
                            state.copy(editor = savedDraft, decks = state.decks.map {
                                if (it.id == deck.id) it.copy(name = deck.name, visibility = deck.visibility) else it
                            })
                        }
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
            val result = decksRepository.listDecks(limit = DecksPageSize, offset = offset)
            ensureActive()
            result.fold(
                onSuccess = { page ->
                    loadedPageCount++
                    mViewState.update {
                        it.copy(
                            decks = (it.decks + page.decks).distinctBy { deck -> deck.id },
                            nextOffset = page.nextOffsetAfter(offset),
                            isLoading = false
                        )
                    }
                },
                onFailure = { showListError(R.string.decks_error_load) }
            )
        }
    }

    private fun refreshDecks(pullToRefresh: Boolean = false, preserveLoadedPages: Boolean = false) {
        val current = this.state.value
        if (current.departingDeckId != null || current.deckDeletion?.isDeleting == true) return
        val createdId = this.deckToLocate
        val pageCount = if (createdId != null || preserveLoadedPages) this.loadedPageCount.coerceAtLeast(1) else 1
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
            val decks = mutableListOf<Deck>()
            var nextOffset: Long? = 0L
            var refreshedPages = 0
            while (refreshedPages < pageCount) {
                val offset = nextOffset ?: break
                val result = decksRepository.listDecks(limit = DecksPageSize, offset = offset)
                ensureActive()
                val page = result.getOrElse {
                    if (pullToRefresh) {
                        showRefreshError()
                    } else {
                        showListError(R.string.decks_error_refresh_after_create)
                    }
                    return@launch
                }
                decks += page.decks
                nextOffset = page.nextOffsetAfter(offset)
                refreshedPages++
            }
            loadedPageCount = refreshedPages
            deckToLocate = null
            mViewState.update {
                it.copy(
                    decks = decks.distinctBy { deck -> deck.id },
                    nextOffset = nextOffset,
                    isLoading = false,
                    isRefreshing = false,
                    loadError = null,
                    insertedDeckId = createdId?.takeIf { id -> decks.any { deck -> deck.id == id } }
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
