package com.slouka.app.ui.screens.wordcard.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.decks.DeckCardDetails
import com.slouka.app.decks.DecksRepository
import com.slouka.app.settings.AppSettingsRepository
import com.slouka.app.ui.UiText
import com.slouka.app.words.WordExample
import com.slouka.app.words.WordMeaning
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
internal class WordCardEditorViewModel @Inject constructor(
    private val decksRepository: DecksRepository,
    private val settings: AppSettingsRepository
) : ViewModel() {
    private val mViewState = MutableStateFlow<WordCardEditorViewState?>(null)
    private val mEffects = Channel<WordCardSaved>(Channel.BUFFERED)
    private var original: DeckCardDetails? = null
    private var decksJob: Job? = null

    val state = this.mViewState.asStateFlow()
    val effects = this.mEffects.receiveAsFlow()

    fun onEvent(event: WordCardEditorViewEvent) {
        val current = this.state.value
        if (current == null) {
            when (event) {
                is WordCardEditorViewEvent.AddCard -> {
                    this.mViewState.value = WordCardEditorViewState(
                        word = "",
                        meanings = listOf(WordMeaning("")),
                        deck = event.deck
                    )
                }
                is WordCardEditorViewEvent.AddFromSearch -> {
                    val dictionary = event.result.dictionaryName.takeIf { it.isNotBlank() }
                    this.mViewState.value = WordCardEditorViewState(
                        word = event.result.word,
                        meanings = event.result.meanings.map { it.copy(dictionaryName = dictionary) }
                            .ifEmpty { listOf(WordMeaning("")) },
                        source = WordCardEditorSource.SEARCH,
                        deck = event.deck
                    )
                    if (event.deck == null) this.loadDecks()
                }
                is WordCardEditorViewEvent.EditCard -> {
                    val details = event.details
                    this.original = details
                    this.mViewState.value = WordCardEditorViewState(
                        word = details.card.word,
                        meanings = details.meanings,
                        source = event.source,
                        note = details.note.orEmpty(),
                        cardId = details.card.id,
                        deck = event.deck,
                        nextDeckOffset = null
                    )
                }
                else -> Unit
            }
            return
        }
        if (current.isClosing) {
            if (event == WordCardEditorViewEvent.Closed) {
                this.original = null
                this.mViewState.value = null
            }
            return
        }
        if (current.isSaving) return

        when (event) {
            is WordCardEditorViewEvent.WordChanged -> this.editCreation { it.copy(word = event.value) }
            is WordCardEditorViewEvent.DefinitionChanged ->
                this.editMeaning(event.meaning) { it.copy(definition = event.value) }
            is WordCardEditorViewEvent.DictionaryChanged -> if (!current.isEditing) {
                this.editMeaning(event.meaning) { it.copy(dictionaryName = event.value) }
            }
            is WordCardEditorViewEvent.NoteChanged -> this.editDraft { it.copy(note = event.value) }
            is WordCardEditorViewEvent.ExampleChanged -> this.editMeaning(event.meaning) { meaning ->
                meaning.copy(examples = meaning.examples.mapIndexed { index, example ->
                    if (index == event.example) example.copy(text = event.value) else example
                })
            }
            WordCardEditorViewEvent.AddMeaning -> this.editCreation { it.copy(meanings = it.meanings + WordMeaning("")) }
            is WordCardEditorViewEvent.RemoveMeaning -> this.editCreation {
                if (it.meanings.size > 1) it.copy(meanings = it.meanings.filterIndexed { index, _ -> index != event.meaning }) else it
            }
            is WordCardEditorViewEvent.AddExample -> if (!current.isEditing) {
                this.editMeaning(event.meaning) { it.copy(examples = it.examples + WordExample("")) }
            }
            is WordCardEditorViewEvent.RemoveExample -> this.editMeaning(event.meaning) { meaning ->
                meaning.copy(examples = meaning.examples.filterIndexed { index, _ -> index != event.example })
            }
            WordCardEditorViewEvent.OpenDeckPicker -> if (!current.isEditing) {
                this.mViewState.update { it?.copy(isDeckPickerOpen = true) }
                if (current.decks.isEmpty() && current.deckLoadError == null) this.loadDecks()
            }
            WordCardEditorViewEvent.DismissDeckPicker -> this.mViewState.update { it?.copy(isDeckPickerOpen = false) }
            WordCardEditorViewEvent.LoadMoreDecks -> if (current.deckLoadError == null) this.loadDecks()
            WordCardEditorViewEvent.RetryDecks -> this.loadDecks()
            is WordCardEditorViewEvent.DeckSelected -> if (!current.isEditing && event.deck in current.decks) {
                this.editDraft { it.copy(deck = event.deck, isDeckPickerOpen = false) }
            }
            WordCardEditorViewEvent.Save -> this.save(current)
            WordCardEditorViewEvent.Dismiss -> this.dismiss()
            WordCardEditorViewEvent.Closed, is WordCardEditorViewEvent.AddCard,
            is WordCardEditorViewEvent.AddFromSearch, is WordCardEditorViewEvent.EditCard -> Unit
        }
    }

    private fun editCreation(edit: (WordCardEditorViewState) -> WordCardEditorViewState) =
        this.editDraft { if (it.isEditing) it else edit(it) }

    private fun editMeaning(index: Int, edit: (WordMeaning) -> WordMeaning) = this.editDraft { draft ->
        draft.copy(meanings = draft.meanings.mapIndexed { position, meaning -> if (position == index) edit(meaning) else meaning })
    }

    private fun editDraft(edit: (WordCardEditorViewState) -> WordCardEditorViewState) {
        this.mViewState.update { it?.let(edit)?.copy(error = null) }
    }

    private fun loadDecks() {
        val draft = this.state.value ?: return
        var offset = draft.nextDeckOffset ?: return
        if (draft.isLoadingDecks || draft.isEditing) return

        this.mViewState.update { it?.copy(isLoadingDecks = true, deckLoadError = null) }
        this.decksJob = this.viewModelScope.launch {
            val lastDeckId = settings.lastCardDeckId
            val cached = decksRepository.observeDecks().first().map { WordCardDeck(it.id, it.name) }
            mViewState.update { it?.copy(decks = cached, deck = it.deck ?: cached.firstOrNull { deck -> deck.id == lastDeckId }) }
            while (true) {
                val page = decksRepository.listDecks(limit = 50, offset = offset).getOrElse {
                    mViewState.update {
                        it?.copy(
                            deck = it.deck ?: it.decks.singleOrNull(),
                            isLoadingDecks = false,
                            deckLoadError = UiText.Resource(R.string.decks_error_load)
                        )
                    }
                    return@launch
                }
                val decks = decksRepository.observeDecks().first().map { WordCardDeck(it.id, it.name) }
                val current = state.value ?: return@launch
                val next = (page.offset + page.decks.size).takeIf { it > offset && it < page.total }
                val selected = current.deck ?: decks.firstOrNull { it.id == lastDeckId }
                    ?: decks.singleOrNull()?.takeIf { next == null }
                val findLastDeck = selected == null && lastDeckId != null && next != null && !current.isDeckPickerOpen
                mViewState.value = current.copy(deck = selected, decks = decks, nextDeckOffset = next, isLoadingDecks = findLastDeck)
                if (!findLastDeck) return@launch
                offset = next
            }
        }
    }

    private fun save(draft: WordCardEditorViewState) {
        val deck = draft.deck ?: return
        val word = draft.word.trim()
        val error = this.validate(draft, word)
        if (error != null) {
            this.mViewState.value = draft.copy(error = error)
            return
        }
        this.decksJob?.cancel()
        this.mViewState.value = draft.copy(isSaving = true, isLoadingDecks = false, error = null)
        this.viewModelScope.launch {
            val before = original
            var reported = before
            val failure = try {
                val draftToSave = if (before == null) {
                    val meanings = draft.meanings.map { it.copy(dictionaryName = it.dictionaryName?.takeIf { name -> name.isNotBlank() }) }
                    val created = decksRepository.createCard(deck.id, word, meanings).getOrThrow()
                    original = created
                    reported = created
                    settings.rememberCardDeck(deck.id)
                    mEffects.trySend(WordCardSaved(deck.id, created, isNewCard = true))
                    draft.copy(meanings = created.meanings)
                } else draft
                saveChanges(deck.id, draftToSave)
                null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                failure
            }
            val committed = original
            if (committed != null && committed != reported) {
                mEffects.trySend(WordCardSaved(deck.id, committed, isNewCard = false))
            }
            if (failure == null) {
                dismiss()
            } else {
                val message = when {
                    before == null && committed != null -> R.string.word_card_editor_note_failed_after_create
                    committed != before -> R.string.word_card_editor_partial_save
                    else -> R.string.word_card_editor_save_error
                }
                mViewState.update {
                    val active = if (before == null && committed != null) {
                        it?.copy(word = committed.card.word, meanings = committed.meanings, cardId = committed.card.id)
                    } else it
                    active?.copy(isSaving = false, error = UiText.Resource(message))
                }
            }
        }
    }

    private suspend fun saveChanges(deckId: String, draft: WordCardEditorViewState) {
        val cardId = checkNotNull(this.original).card.id
        for (desired in draft.meanings) {
            val meaningId = checkNotNull(desired.id)
            val initial = checkNotNull(this.original).meanings.first { it.id == meaningId }
            val current = if (initial.definition != desired.definition) {
                this.decksRepository.updateCardMeaning(deckId, cardId, meaningId, desired.definition).getOrThrow()
                    .also { this.recordMeaning(it) }
            } else initial

            val desiredExamples = desired.examples.associateBy { it.id }
            var saved = current
            for (example in current.examples) {
                val exampleId = checkNotNull(example.id)
                val replacement = desiredExamples[exampleId]
                if (replacement == null) {
                    this.decksRepository.deleteCardExample(deckId, cardId, meaningId, exampleId).getOrThrow()
                    saved = saved.copy(examples = saved.examples.filterNot { it.id == exampleId })
                    this.recordMeaning(saved)
                } else if (replacement.text != example.text) {
                    val edited = this.decksRepository.updateCardExample(deckId, cardId, meaningId, exampleId, replacement.text).getOrThrow()
                    saved = saved.copy(examples = saved.examples.map { if (it.id == exampleId) edited else it })
                    this.recordMeaning(saved)
                }
            }
        }
        val current = checkNotNull(this.original)
        val note = draft.note.takeIf { it.isNotBlank() }
        if (note != current.note?.takeIf { it.isNotBlank() }) {
            this.original = current.copy(note = this.decksRepository.updateCardNote(deckId, cardId, note).getOrThrow())
        }
    }

    private fun recordMeaning(meaning: WordMeaning) {
        val card = checkNotNull(this.original)
        this.original = card.copy(meanings = card.meanings.map { if (it.id == meaning.id) meaning else it })
    }

    private fun validate(draft: WordCardEditorViewState, word: String): UiText? {
        val message = when {
            !draft.isEditing && (word.isEmpty() || '\u0000' in word || Character.codePointCount(word, 0, word.length) > 512) ->
                R.string.word_card_editor_word_error
            (!draft.isEditing && draft.meanings.isEmpty()) ||
                draft.meanings.any { it.definition.isBlank() || '\u0000' in it.definition } ->
                R.string.word_card_editor_meaning_error
            draft.meanings.any { meaning -> meaning.examples.any { it.text.isBlank() || '\u0000' in it.text } } ->
                R.string.word_card_editor_example_error
            '\u0000' in draft.note || draft.meanings.any { '\u0000' in it.dictionaryName.orEmpty() } ->
                R.string.word_card_editor_text_error
            else -> return null
        }
        return UiText.Resource(message)
    }

    private fun dismiss() {
        this.decksJob?.cancel()
        this.mViewState.update { it?.copy(isClosing = true, isDeckPickerOpen = false) }
    }
}
