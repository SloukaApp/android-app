package com.slouka.app.ui.views.decos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.theme.SloukaTheme

// The flagpole ends at (6, 19) in the 24 x 24 SportsScore viewport.
private val FlagPivot = TransformOrigin(6f / 24f, 19f / 24f)

@Composable
internal fun AnimatedTourIcon(welcome: Boolean, animated: Boolean, modifier: Modifier = Modifier) {
    val rotation = remember(welcome, animated) {
        Animatable(when {
            !animated -> 0f
            welcome -> -110f
            else -> -14f
        })
    }
    LaunchedEffect(rotation) {
        if (!animated) return@LaunchedEffect
        rotation.animateTo(0f, keyframes {
            delayMillis = 120
            durationMillis = 520
            rotation.value at 0 using FastOutSlowInEasing
            if (welcome) {
                8f at 315 using FastOutSlowInEasing
            } else {
                12f at 180 using FastOutSlowInEasing
                -5f at 350 using FastOutSlowInEasing
            }
        })
    }
    Icon(
        imageVector = if (welcome) Icons.Rounded.Explore else Icons.Rounded.SportsScore,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier.graphicsLayer {
            transformOrigin = if (welcome) TransformOrigin.Center else FlagPivot
            rotationZ = rotation.value
        }
    )
}

@Preview
@Composable
private fun AnimatedTourIconPreview() {
    SloukaTheme {
        Row {
            AnimatedTourIcon(welcome = true, animated = false, modifier = Modifier.size(36.dp))
            AnimatedTourIcon(welcome = false, animated = false, modifier = Modifier.size(36.dp))
        }
    }
}
