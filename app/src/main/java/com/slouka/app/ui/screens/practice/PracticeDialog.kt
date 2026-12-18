package com.slouka.app.ui.screens.practice

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.slouka.app.ui.animations.PredictiveBackAnimation
import com.slouka.app.ui.animations.revealContainer
import com.slouka.app.ui.onboarding.LocalOnboarding
import com.slouka.app.ui.onboarding.OnboardingOverlay
import com.slouka.app.ui.onboarding.OnboardingStep
import com.slouka.app.ui.onboarding.OnboardingTarget
import com.slouka.app.ui.onboarding.trackOnboardingInput
import com.slouka.app.ui.screens.practice.model.PracticeRunViewState
import com.slouka.app.ui.screens.practice.model.PracticeViewEvent
import com.slouka.app.ui.views.cards.WordCardAnchor
import kotlin.math.roundToInt

private const val PracticeOpenMillis = 380
private const val PracticeCloseMillis = 320

@Composable
internal fun PracticeDialog(
    state: PracticeRunViewState,
    anchor: WordCardAnchor?,
    onEvent: (PracticeViewEvent) -> Unit
) {
    val dispatch by rememberUpdatedState(onEvent)
    val dismiss = { dispatch(PracticeViewEvent.Dismiss) }
    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            dismissOnBackPress = state.finishConfirmation == null,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val window = (LocalView.current.parent as DialogWindowProvider).window
        SideEffect {
            window.setDimAmount(0f)
            window.setWindowAnimations(0)
        }
        val background = MaterialTheme.colorScheme.background
        var origin by remember { mutableStateOf(Offset.Unspecified) }
        val positioned = origin.isSpecified
        val motion = remember { Animatable(if (anchor == null) 1f else 0f) }
        val fullyOpen by remember { derivedStateOf { motion.value == 1f } }

        PredictiveBackAnimation(
            enabled = positioned && !state.isClosing && state.finishConfirmation == null,
            progress = motion,
            onDismiss = dismiss
        )
        LaunchedEffect(positioned, state.isClosing) {
            if (positioned) {
                val duration = if (state.isClosing) (PracticeCloseMillis * motion.value).roundToInt() else PracticeOpenMillis
                motion.animateTo(if (state.isClosing) 0f else 1f, tween(duration, easing = FastOutSlowInEasing))
                if (state.isClosing) dispatch(PracticeViewEvent.Closed)
            }
        }

        val reveal = if (anchor == null) {
            Modifier.graphicsLayer { alpha = motion.value }.background(background)
        } else {
            Modifier.revealContainer(
                anchor = {
                    if (origin.isSpecified) {
                        val bounds = if (state.isClosing) anchor.currentBounds() ?: anchor.bounds else anchor.bounds
                        bounds.translate(-origin)
                    } else null
                },
                shape = anchor.shape,
                container = anchor.color,
                background = background,
                progress = { motion.value }
            )
        }
        Box(Modifier.fillMaxSize().trackOnboardingInput().onGloballyPositioned { origin = it.localToScreen(Offset.Zero) }.then(reveal)) {
            val enabled = fullyOpen && !state.isClosing && state.finishConfirmation == null
            PracticeScreen(
                state,
                onEvent = dispatch,
                enabled = enabled,
                modifier = Modifier
                    .then(if (enabled) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() })
                    .graphicsLayer { alpha = ((motion.value - 0.35f) / 0.65f).coerceIn(0f, 1f) }
            )
            if (LocalOnboarding.current?.step == OnboardingStep.PRACTICE && state.cardId != null) {
                val firstCard = rememberSaveable(state.session?.id) { state.cardId }
                if (enabled && state.cardId == firstCard && !state.isAnswerVisible && state.error == null) {
                    OnboardingOverlay(if (state.grade == null) OnboardingTarget.RATE else OnboardingTarget.ANSWER)
                }
            }
        }
        state.finishConfirmation?.let { confirmation ->
            PracticeFinishDialog(confirmation, onEvent = dispatch)
        }
    }
}
