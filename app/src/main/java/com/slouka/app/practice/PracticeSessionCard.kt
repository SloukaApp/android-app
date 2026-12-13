package com.slouka.app.practice

internal data class PracticeSessionCard(
    val id: String,
    val originalCardId: String,
    val cardId: String?,
    val position: Int,
    val grade: ReviewGrade?,
    val content: PracticeCardContent?,
    val pendingGrade: ReviewGrade? = null
)
