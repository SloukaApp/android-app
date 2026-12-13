package com.slouka.app.practice

internal data class ReviewSchedule(
    val easeFactor: String,
    val interval: Int,
    val repetitions: Int,
    val isNew: Boolean,
    val nextReviewAt: String?,
    val learnedAt: String?
)
