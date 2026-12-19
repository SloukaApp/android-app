package com.slouka.app.ui.animations

import androidx.compose.ui.MotionDurationScale
import kotlin.coroutines.coroutineContext
import kotlin.time.Duration
import kotlinx.coroutines.delay

internal suspend fun animationDelay(duration: Duration) {
    val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    if (scale > 0f) delay(duration * scale.toDouble())
}
