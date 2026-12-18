package com.slouka.app.ui.screens.practice.model

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.practice.PracticeMode
import com.slouka.app.practice.PracticeRepository
import com.slouka.app.practice.PracticeSession
import com.slouka.app.practice.PracticeSessionCard
import com.slouka.app.practice.ReviewGrade
import com.slouka.app.ui.errors.errorState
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

private const val SelectedDeck = "practice_deck"
private const val SelectedMode = "practice_mode"

@HiltViewModel
internal class PracticeViewModel @Inject constructor(
    private val repository: PracticeRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {
    private val mViewState = MutableStateFlow(PracticeViewState(
        mode = PracticeMode.entries.firstOrNull { it.name == savedState.get<String>(SelectedMode) } ?: PracticeMode.FORWARD
    ))
    private val mEffects = Channel<PracticeViewEffect>(Channel.BUFFERED)
    private var activeSessionJob: Job? = null
    private var loadJob: Job? = null
    private var sessionJob: Job? = null
    private var answerJob: Job? = null
    private var needsCountRefresh = false

    val state = this.mViewState.asStateFlow()
    val effects = this.mEffects.receiveAsFlow()

    fun onEvent(event: PracticeViewEvent) {
        val current = this.state.value
        val run = current.run
        if (run?.finishConfirmation != null && event != PracticeViewEvent.DismissFinish &&
            event != PracticeViewEvent.ConfirmFinish && event !is PracticeViewEvent.DecksChanged
        ) return
        when (event) {
            is PracticeViewEvent.DecksChanged -> this.updateDecks(event.decks, event.hasMore)
            is PracticeViewEvent.DeckSelected -> this.select(event.deck, current.mode, saveDeck = true)
            is PracticeViewEvent.ModeSelected -> this.select(current.deck, event.mode)
            PracticeViewEvent.Start -> if (run == null && !this.hasPendingRequest()) {
                current.deck?.let {
                    this.mEffects.trySend(PracticeViewEffect.Started)
                    this.load(PracticeRunViewState(it, current.mode))
                }
            }
            PracticeViewEvent.Retry -> if (run != null && !run.isClosing && run.error?.isWaiting != true) {
                val grade = run.grade
                if (run.card == null && !run.isLoading && run.error != null) this.load(run)
                else if (grade != null) this.rate(run, grade)
            }
            is PracticeViewEvent.Rated -> if (run != null && run.grade == null) this.rate(run, event.grade)
            PracticeViewEvent.ShowAnswer -> if (run?.grade != null && !run.isClosing) {
                this.updateRun { it.copy(isAnswerVisible = true) }
            }
            PracticeViewEvent.Next -> if (run?.canAdvance == true && !run.isClosing) this.next(run)
            PracticeViewEvent.RequestFinish -> if (run?.canFinish == true) {
                this.updateRun { it.copy(finishConfirmation = PracticeFinishViewState()) }
            }
            PracticeViewEvent.DismissFinish -> if (run?.finishConfirmation?.isFinishing == false) {
                this.updateRun { it.copy(finishConfirmation = null) }
            }
            PracticeViewEvent.ConfirmFinish -> if (run?.finishConfirmation != null && run.canFinish && run.finishConfirmation.error?.isWaiting != true) {
                this.finish(run)
            }
            PracticeViewEvent.Dismiss -> if (run != null) this.updateRun { it.copy(isClosing = true) }
            PracticeViewEvent.Closed -> if (run?.isClosing == true) {
                this.sessionJob?.cancel()
                this.mViewState.update { it.copy(run = null) }
                this.refreshCountsIfClosed()
            }
        }
    }

    private fun updateDecks(decks: List<Deck>, hasMore: Boolean) {
        val savedId = this.savedState.get<String>(SelectedDeck)
        val current = this.state.value
        val selected = decks.firstOrNull { it.id == savedId }
            ?: decks.firstOrNull { it.id == current.deck?.id && (savedId == null || hasMore) }
            ?: decks.firstOrNull { it.cardCounts.due + it.cardCounts.new > 0 }
            ?: decks.firstOrNull()
        if (savedId != null && !hasMore && decks.isNotEmpty() && selected?.id != savedId) {
            this.savedState.remove<String>(SelectedDeck)
        }
        this.select(selected, current.mode)
    }

    private fun select(deck: Deck?, mode: PracticeMode, saveDeck: Boolean = false) {
        val current = this.state.value
        if (saveDeck && deck != null) this.savedState[SelectedDeck] = deck.id
        this.savedState[SelectedMode] = mode.name
        if (current.deck?.id == deck?.id && current.mode == mode) {
            this.mViewState.update { it.copy(deck = deck) }
            return
        }
        this.activeSessionJob?.cancel()
        this.mViewState.update { it.copy(deck = deck, mode = mode, hasActiveSession = false) }
        if (deck != null) this.activeSessionJob = this.viewModelScope.launch {
            repository.observeActiveSession(deck.id, mode).collect { session ->
                mViewState.update { it.copy(hasActiveSession = session != null) }
            }
        }
    }

    private fun hasPendingRequest() = this.loadJob?.isActive == true || this.answerJob?.isActive == true

    private fun load(run: PracticeRunViewState) {
        this.mViewState.update { it.copy(run = run.copy(isLoading = true, error = null)) }
        this.loadJob = this.viewModelScope.launch {
            val cached = repository.observeActiveSession(run.deck.id, run.mode).first()
            val result = if (cached == null) repository.startSession(run.deck.id, run.mode)
            else repository.resumeSession(cached.id)
            ensureActive()
            val session = result.getOrNull() ?: cached
            if (cached != null && session != null && session.answered > cached.answered) {
                mEffects.trySend(PracticeViewEffect.ReviewConfirmed(acceptedAt = null))
            }
            val card = session?.nextCard()
            updateRun { current ->
                current.copy(
                    session = session,
                    cardId = card?.id,
                    isLoading = false,
                    error = if (session == null) result.exceptionOrNull()?.errorState(R.string.practice_load_error) else null
                )
            }
            if (session != null && state.value.run?.isClosing == false) observeSession(session.id)
        }
    }

    private fun observeSession(id: String) {
        this.sessionJob?.cancel()
        this.sessionJob = this.viewModelScope.launch {
            repository.observeSession(id).collect { session ->
                if (session == null) return@collect
                updateRun { run ->
                    val current = session.cards.firstOrNull { it.id == run.cardId }
                    if (run.cardId == null || current?.isAvailable == true) {
                        run.copy(session = session, error = run.error.takeUnless { current?.grade != null })
                    } else {
                        run.copy(session = session).display(session.nextCard())
                    }
                }
            }
        }
    }

    private fun rate(run: PracticeRunViewState, grade: ReviewGrade) {
        val card = run.card ?: return
        val session = run.session ?: return
        if (run.isLoading || run.isSubmitting || run.isClosing || card.grade != null ||
            this.answerJob?.isActive == true || (run.grade != null && run.grade != grade)
        ) return
        this.updateRun { it.copy(chosenGrade = grade, isSubmitting = true, error = null) }
        this.answerJob = this.viewModelScope.launch {
            val result = repository.submitAnswer(session.id, card.id, grade)
            ensureActive()
            updateRun {
                if (it.session?.id != session.id || it.cardId != card.id) it
                else it.copy(isSubmitting = false, error = result.exceptionOrNull()?.errorState(R.string.practice_rate_error))
            }
            result.onSuccess { answer ->
                mEffects.trySend(PracticeViewEffect.ReviewConfirmed(answer.acceptedAt))
                needsCountRefresh = true
                refreshCountsIfClosed()
            }
        }
    }

    private fun finish(run: PracticeRunViewState) {
        val session = run.session ?: return
        this.updateRun { it.copy(finishConfirmation = PracticeFinishViewState(isFinishing = true)) }
        this.viewModelScope.launch {
            val result = repository.finishSession(session.id)
            ensureActive()
            result.fold(
                onSuccess = { finished ->
                    sessionJob?.cancel()
                    needsCountRefresh = true
                    updateRun { it.copy(session = finished, finishConfirmation = null).display(null) }
                },
                onFailure = {
                    val error = it.errorState(R.string.practice_finish_error)
                    updateRun { it.copy(finishConfirmation = PracticeFinishViewState(error = error)) }
                }
            )
        }
    }

    private fun refreshCountsIfClosed() {
        if (this.needsCountRefresh && this.state.value.run == null) {
            this.needsCountRefresh = false
            this.mEffects.trySend(PracticeViewEffect.RefreshDeckCounts)
        }
    }

    private fun next(run: PracticeRunViewState) {
        val session = run.session ?: return
        this.updateRun { it.display(session.nextCard()) }
    }

    private fun PracticeSession.nextCard() =
        if (this.isFinished) null else this.cards.firstOrNull { it.grade == null && it.isAvailable }

    private val PracticeSessionCard.isAvailable: Boolean get() = this.cardId != null && this.content != null

    private fun PracticeRunViewState.display(card: PracticeSessionCard?) = this.copy(
        cardId = card?.id, chosenGrade = null, isAnswerVisible = false, isSubmitting = false, error = null
    )

    private fun updateRun(transform: (PracticeRunViewState) -> PracticeRunViewState) {
        this.mViewState.update { it.copy(run = it.run?.let(transform)) }
    }
}
