package com.slouka.app.ui.views.decos

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.theme.SloukaTheme

@Composable
internal fun AnimatedNotificationBell(enabled: Boolean, modifier: Modifier = Modifier) {
    val rotation = remember { Animatable(0f) }
    val fill by animateFloatAsState(if (enabled) 1f else 0f, tween(220), label = "bell_fill")
    val color by animateColorAsState(
        if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "bell_color"
    )
    val background = MaterialTheme.colorScheme.surfaceContainerHigh
    var previous by remember { mutableStateOf(enabled) }
    LaunchedEffect(enabled) {
        val ring = enabled && !previous
        previous = enabled
        if (ring) {
            rotation.animateTo(0f, keyframes {
                durationMillis = 560
                -18f at 100
                14f at 215
                -8f at 330
                4f at 445
            })
        } else rotation.animateTo(0f, tween(160))
    }
    Box(modifier.graphicsLayer {
        transformOrigin = TransformOrigin(0.5f, 0.18f)
        rotationZ = rotation.value
    }.drawWithContent {
        drawContent()
        if (fill < 1f) {
            val start = Offset(size.width * 0.16f, size.height * 0.16f)
            val end = start + Offset(size.width, size.height) * (0.68f * (1f - fill))
            drawLine(background, start, end, size.width * 0.17f, StrokeCap.Round)
            drawLine(color, start, end, size.width * 0.08f, StrokeCap.Round)
        }
    }) {
        Icon(Icons.Rounded.NotificationsNone, null, Modifier.fillMaxSize(), tint = color)
        Icon(Icons.Rounded.Notifications, null, Modifier.fillMaxSize().graphicsLayer { alpha = fill }, tint = color)
    }
}

@Preview
@Composable
private fun AnimatedNotificationBellPreview() {
    SloukaTheme {
        Row {
            AnimatedNotificationBell(false, Modifier.size(28.dp))
            AnimatedNotificationBell(true, Modifier.size(28.dp))
        }
    }
}
