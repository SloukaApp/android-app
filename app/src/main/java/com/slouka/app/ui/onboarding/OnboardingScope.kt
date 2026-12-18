package com.slouka.app.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import com.slouka.app.ui.animations.visibleBoundsOnScreen

internal val LocalOnboarding = compositionLocalOf<OnboardingScope?> { null }

internal class OnboardingScope(
    val state: State<OnboardingViewState>,
    val animated: State<Boolean>,
    val dispatch: (OnboardingViewEvent) -> Unit,
    val replay: () -> Unit
) {
    val step get() = this.state.value.step
    val anchors = mutableStateMapOf<OnboardingTarget, Rect>()
    var pointer by mutableStateOf(PointerType.Touch)
}

@Composable
internal fun Modifier.onboardingTarget(target: OnboardingTarget): Modifier {
    val tour = LocalOnboarding.current ?: return this
    if (tour.step == null) return this
    val anchor = remember(tour, target) { mutableStateOf<Rect?>(null) }
    DisposableEffect(tour, target) {
        onDispose {
            if (tour.anchors[target] == anchor.value) tour.anchors.remove(target)
        }
    }
    return this.onGloballyPositioned { coordinates ->
        val bounds = coordinates.visibleBoundsOnScreen()
        anchor.value = bounds
        if (bounds != null) tour.anchors[target] = bounds else tour.anchors.remove(target)
    }
}

@Composable
internal fun Modifier.trackOnboardingInput(): Modifier {
    val tour = LocalOnboarding.current ?: return this
    return this.onPreviewKeyEvent {
        if (it.type == KeyEventType.KeyDown && it.key != Key.Back) tour.pointer = PointerType.Unknown
        false
    }.pointerInput(tour) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Press || event.type == PointerEventType.Move) {
                    event.changes.firstOrNull()?.let { tour.pointer = it.type }
                }
            }
        }
    }
}
