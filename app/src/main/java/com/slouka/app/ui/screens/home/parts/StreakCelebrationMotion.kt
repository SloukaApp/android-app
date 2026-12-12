package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.slouka.app.ui.views.decos.FlameIgnitionMillis
import kotlinx.coroutines.delay

@Stable
internal class StreakCelebrationMotion {
    private val opening = Animatable(1f)
    val aperture: Float get() = this.opening.value
    var ignited by mutableStateOf(false)
        private set
    var reopening by mutableStateOf(false)
        private set

    suspend fun play(animateFlame: Boolean) {
        this.opening.animateTo(0f, tween(470, easing = FastOutSlowInEasing))
        this.ignited = true
        delay(if (animateFlame) FlameIgnitionMillis.toLong() else 600L)
        this.reopening = true
        this.opening.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
    }
}
