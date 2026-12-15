package com.slouka.app.ui.screens.deckcards.model

import com.slouka.app.decks.DeckCard
import kotlin.time.Instant

internal data class CardLearningProgress(
    val isNew: Boolean,
    val consecutiveSuccesses: Int? = null,
    val nextReviewAt: Instant? = null,
    val intervalDays: Int? = null,
    val firstSuccessAt: Instant? = null
) {
    companion object {
        fun from(card: DeckCard): CardLearningProgress {
            if (card.isNew) return CardLearningProgress(isNew = true)
            return CardLearningProgress(
                isNew = false,
                consecutiveSuccesses = card.repetitions?.takeIf { it >= 0 },
                nextReviewAt = card.nextReviewAt?.let(Instant::parseOrNull),
                intervalDays = card.interval?.takeIf { it > 0 },
                firstSuccessAt = card.learnedAt?.let(Instant::parseOrNull)
            )
        }
    }
}
