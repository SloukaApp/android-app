package com.slouka.app.ui.screens.practice

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.slouka.app.ui.onboarding.LocalOnboarding
import com.slouka.app.ui.onboarding.OnboardingOverlay
import com.slouka.app.ui.onboarding.OnboardingStep
import com.slouka.app.ui.onboarding.OnboardingTarget
import com.slouka.app.ui.onboarding.trackOnboardingInput
import com.slouka.app.ui.screens.practice.model.PracticeRunViewState
import com.slouka.app.ui.screens.practice.model.PracticeViewEvent
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.dialogs.RevealingDialog

@Composable
internal fun PracticeDialog(
    state: PracticeRunViewState,
    anchor: WordCardAnchor?,
    onEvent: (PracticeViewEvent) -> Unit
) {
    val dispatch by rememberUpdatedState(onEvent)
    RevealingDialog(
        anchor = anchor,
        closing = state.isClosing,
        onDismiss = { dispatch(PracticeViewEvent.Dismiss) },
        onClosed = { dispatch(PracticeViewEvent.Closed) },
        modifier = Modifier.trackOnboardingInput(),
        allowDismiss = state.finishConfirmation == null
    ) { appearance, enabled ->
        PracticeScreen(state, onEvent = dispatch, enabled = enabled, modifier = appearance)
        if (LocalOnboarding.current?.step == OnboardingStep.PRACTICE && state.cardId != null) {
            val firstCard = rememberSaveable(state.session?.id) { state.cardId }
            if (enabled && state.cardId == firstCard && !state.isAnswerVisible && state.error == null) {
                OnboardingOverlay(if (state.grade == null) OnboardingTarget.RATE else OnboardingTarget.ANSWER)
            }
        }
        state.finishConfirmation?.let { confirmation ->
            PracticeFinishDialog(confirmation, onEvent = dispatch)
        }
    }
}
