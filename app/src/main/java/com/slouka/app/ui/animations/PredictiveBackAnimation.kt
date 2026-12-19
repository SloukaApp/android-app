package com.slouka.app.ui.animations

import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.slouka.app.ui.theme.LocalDynamicAnimations
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal const val PredictiveBackPreviewFraction = 0.1f
private val PredictiveBackPreviewEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

@Composable
internal fun PredictiveBackAnimation(
    enabled: Boolean,
    progress: Animatable<Float, AnimationVector1D>,
    onDismiss: () -> Unit,
    onStarted: () -> Unit = {},
    onRestored: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val animated by rememberUpdatedState(LocalDynamicAnimations.current)
    val canRestore by rememberUpdatedState(enabled)
    val dismiss by rememberUpdatedState(onDismiss)
    val start by rememberUpdatedState(onStarted)
    val restored by rememberUpdatedState(onRestored)
    val lifecycleOwner = LocalLifecycleOwner.current
    val dispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher

    // Use the dispatcher callbacks so a completed or canceled gesture always releases the next Back press.
    val handler = remember(progress, scope) {
        object : OnBackPressedCallback(enabled) {
            private var initialProgress = 1f
            private var motion: Job? = null

            override fun handleOnBackStarted(backEvent: BackEventCompat) {
                this.motion?.cancel()
                this.initialProgress = progress.value
                start()
            }

            override fun handleOnBackProgressed(backEvent: BackEventCompat) {
                if (!animated) return
                this.motion?.cancel()
                val previewEnd = minOf(this.initialProgress, 1f - PredictiveBackPreviewFraction)
                // The system already animates button progress with a spring.
                val preview = when (backEvent.swipeEdge) {
                    BackEventCompat.EDGE_LEFT, BackEventCompat.EDGE_RIGHT ->
                        PredictiveBackPreviewEasing.transform(backEvent.progress)
                    else -> backEvent.progress
                }
                val target = lerp(this.initialProgress, previewEnd, preview)
                this.motion = scope.launch { progress.snapTo(target) }
            }

            override fun handleOnBackCancelled() {
                this.motion?.cancel()
                this.motion = scope.launch {
                    if (canRestore) {
                        progress.animateTo(1f, tween(240))
                        restored()
                    }
                }
            }

            override fun handleOnBackPressed() {
                this.motion?.cancel()
                dismiss()
            }
        }
    }

    SideEffect { handler.isEnabled = enabled }
    DisposableEffect(lifecycleOwner, dispatcher, handler) {
        dispatcher.addCallback(lifecycleOwner, handler)
        onDispose { handler.remove() }
    }
}
