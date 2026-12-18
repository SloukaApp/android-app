package com.slouka.app.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.slouka.app.R
import com.slouka.app.ui.views.decos.AnimatedTourIcon

@Composable
internal fun OnboardingDialog(
    state: OnboardingViewState,
    animated: Boolean,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
    onSettings: () -> Unit
) {
    val welcome = state.step == OnboardingStep.WELCOME
    val colors = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        val progress = remember { Animatable(if (animated) 0f else 1f) }
        LaunchedEffect(Unit) { if (animated) progress.animateTo(1f, tween(360)) }
        Surface(
            modifier = Modifier.wrapContentWidth().widthIn(max = 380.dp).fillMaxWidth().trackOnboardingInput().graphicsLayer {
                alpha = progress.value
                translationY = 24.dp.toPx() * (1f - progress.value)
                scaleX = 0.93f + 0.07f * progress.value
                scaleY = scaleX
            },
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedTourIcon(welcome, animated, Modifier.size(36.dp))
                Text(
                    stringResource(if (welcome) R.string.tour_welcome else R.string.tour_finish),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                val description = when {
                    welcome -> R.string.tour_welcome_body
                    state.addedCard -> R.string.tour_added
                    state.createdDeck -> R.string.tour_created
                    else -> R.string.tour_finish_body
                }
                Text(stringResource(description), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
                Button(onClick = onNext, modifier = Modifier.padding(top = 4.dp).fillMaxWidth()) {
                    Text(stringResource(if (welcome) R.string.tour_start else R.string.tour_done))
                }
                TextButton(onClick = if (welcome) onDismiss else onSettings) {
                    Text(stringResource(if (welcome) R.string.tour_skip else R.string.tour_reminders))
                }
            }
        }
    }
}
