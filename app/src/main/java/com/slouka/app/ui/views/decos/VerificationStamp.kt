package com.slouka.app.ui.views.decos

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

@Composable
internal fun VerificationStamp(
    impression: State<Float>,
    modifier: Modifier = Modifier,
    initialScale: Float = 1.35f,
    fadeInFraction: Float = 1f,
    content: @Composable () -> Unit
) {
    val ink = MaterialTheme.colorScheme.primary

    CompositionLocalProvider(LocalContentColor provides ink) {
        Box(
            modifier = modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .graphicsLayer {
                    val progress = impression.value
                    alpha = (progress / fadeInFraction).coerceAtMost(1f)
                    scaleX = lerp(initialScale, 1f, progress)
                    scaleY = scaleX
                    rotationZ = -8f
                }
                .border(2.dp, ink, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
