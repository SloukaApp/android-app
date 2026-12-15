package com.slouka.app.ui.screens.practice.model

import kotlin.time.Instant

internal sealed interface PracticeViewEffect {
    data object RefreshDeckCounts : PracticeViewEffect
    data object Started : PracticeViewEffect
    data class ReviewConfirmed(val acceptedAt: Instant?) : PracticeViewEffect
}
