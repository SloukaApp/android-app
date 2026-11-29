package com.slouka.app.ui.screens.home.model

import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckPage
import com.slouka.app.decks.DecksRepository
import com.slouka.app.ui.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val DecksPageSize = 20
private const val MaxDeckNameLength = 100
internal const val DeckRefreshErrorDurationMillis = 5_000L

@HiltViewModel
internal class DecksViewModel @Inject constructor(
    private val decksRepository: DecksRepository
) : ViewModel() {
    private val mViewState = MutableStateFlow(DecksViewState())
    private var listJob: Job? = null
    private var refreshErrorJob: Job? = null
    private var loadedPageCount = 0
    private var deckToLocate: String? = null

    val state = this.mViewState.asStateFlow()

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
            DecksViewEvent.OpenCreation -> if (current.editor == null && current.menuDeckId == null && !current.isRefreshing) {
                this.mViewState.update { it.copy(editor = DeckEditorViewState()) }
            }
            is DecksViewEvent.OpenMenu -> if (current.editor == null && current.menuDeckId == null &&
                !current.isRefreshing && current.insertedDeckId == null && current.decks.any { it.id == event.id }
            ) {
                this.mViewState.update { it.copy(menuDeckId = event.id) }
            }
            DecksViewEvent.DismissMenu -> this.mViewState.update { it.copy(menuDeckId = null) }
            DecksViewEvent.EditSelectedDeck -> current.decks.firstOrNull { it.id == current.menuDeckId }?.let { deck ->
                this.mViewState.update {
                    it.copy(menuDeckId = null, editor = DeckEditorViewState(deckId = deck.id, name = deck.name))
                }
            }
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
        if (current.isLoading || current.isRefreshing) return

        this.mViewState.value = current.copy(isLoading = true, loadError = null)
        this.listJob = this.viewModelScope.launch {
            decksRepository.listDecks(limit = DecksPageSize, offset = offset).fold(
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
                val page = decksRepository.listDecks(limit = DecksPageSize, offset = offset).getOrElse {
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
