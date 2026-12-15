package com.slouka.app.practice

import kotlin.time.Instant

internal data class PracticeAnswerResult(val grade: ReviewGrade, val acceptedAt: Instant? = null)
