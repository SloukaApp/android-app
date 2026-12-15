package com.slouka.app.practice

internal data class PracticeSession(
    val id: String,
    val deckId: String?,
    val mode: PracticeMode,
    val startedAt: String,
    val finishedAt: String?,
    val finishReason: PracticeFinishReason?,
    val cards: List<PracticeSessionCard>,
    val answered: Int,
    val successful: Int
) {
    val isFinished: Boolean get() = this.finishedAt != null || this.finishReason != null
    val successRate: Double? get() = if (this.answered > 0) this.successful.toDouble() / this.answered else null
}
