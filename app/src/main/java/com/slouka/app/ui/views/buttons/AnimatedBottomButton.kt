package com.slouka.app.ui.views.buttons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.adaptive.AdaptiveActionBar
import com.slouka.app.ui.adaptive.currentAppWindowInfo

@Composable
fun AnimatedBottomButton(
    visible: Boolean,
    onClick: () -> Unit,
    text: String,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { fullHeight -> fullHeight },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow
            )
        ),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = tween(durationMillis = 250)
        ) + fadeOut(),
        modifier = modifier
    ) {
        AdaptiveActionBar(
            floating = currentAppWindowInfo().useFloatingActions,
            compactPadding = PaddingValues(10.dp)
        ) { buttonModifier ->
            Button(onClick = onClick, modifier = buttonModifier.fillMaxWidth(), enabled = enabled) {
                PrimaryButtonLabel(text)
            }
        }
    }
}
