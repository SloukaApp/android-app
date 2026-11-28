package com.slouka.app.ui.animations

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun PredictiveBackAnimation(
    enabled: Boolean,
    progress: Animatable<Float, AnimationVector1D>,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val canRestore by rememberUpdatedState(enabled)
    val dismiss by rememberUpdatedState(onDismiss)

    PredictiveBackHandler(enabled = enabled) { events ->
        val initialProgress = progress.value
        try {
            events.collect { event -> progress.snapTo(initialProgress * (1f - event.progress)) }
        } catch (cancelled: CancellationException) {
            scope.launch {
                if (canRestore) progress.animateTo(1f, tween(240))
            }
            throw cancelled
        }
        dismiss()
    }
}
