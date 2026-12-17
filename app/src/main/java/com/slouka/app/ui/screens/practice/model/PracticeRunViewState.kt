package com.slouka.app.ui.screens.practice.model

import com.slouka.app.decks.Deck
import com.slouka.app.practice.PracticeMode
import com.slouka.app.practice.PracticeSession
import com.slouka.app.practice.PracticeSessionCard
import com.slouka.app.practice.ReviewGrade
import com.slouka.app.ui.errors.ErrorViewState

internal data class PracticeRunViewState(
    val deck: Deck,
    val mode: PracticeMode,
    val session: PracticeSession? = null,
    val cardId: String? = null,
    val chosenGrade: ReviewGrade? = null,
    val isAnswerVisible: Boolean = false,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val isClosing: Boolean = false,
    val finishConfirmation: PracticeFinishViewState? = null,
    val error: ErrorViewState? = null
) {
    val card: PracticeSessionCard? get() = session?.cards?.firstOrNull { it.id == cardId }
    val grade: ReviewGrade? get() = card?.grade ?: card?.pendingGrade ?: chosenGrade
    val canAdvance: Boolean get() = card?.grade != null && !isSubmitting
    val canFinish: Boolean
        get() = session != null && !session.isFinished && !isLoading && !isClosing && !isSubmitting &&
            finishConfirmation?.isFinishing != true && (chosenGrade == null || card?.grade != null) &&
            session.cards.none { it.pendingGrade != null }
    val cardNumber: Int get() = session?.cards?.indexOfFirst { it.id == cardId }?.plus(1) ?: 0
}
