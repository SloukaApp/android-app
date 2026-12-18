package com.slouka.app.ui.views.decos

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.theme.SloukaTheme

@Composable
internal fun AnimatedGestureIcon(
    pointer: PointerType,
    animated: Boolean,
    modifier: Modifier = Modifier,
    swipe: Boolean = false,
    hold: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val keyboard = pointer == PointerType.Unknown
    val icon = when (pointer) {
        PointerType.Mouse -> Icons.Rounded.NorthWest
        PointerType.Stylus, PointerType.Eraser -> Icons.Rounded.Edit
        PointerType.Unknown -> Icons.AutoMirrored.Rounded.KeyboardReturn
        else -> Icons.Rounded.TouchApp
    }
    val phase = if (animated) {
        rememberInfiniteTransition(label = "touch").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1560, easing = LinearEasing)),
            label = "tap"
        )
    } else null
    Box(modifier.size(36.dp).drawBehind {
        val time = phase?.value ?: return@drawBehind
        val ripple = ((time - 0.28f) / 0.42f).coerceIn(0f, 1f)
        if (!swipe && ripple > 0f) {
            drawCircle(colors.primaryContainer, radius = (14f + 15f * ripple).dp.toPx(),
                alpha = 1f - ripple, style = Stroke(2.dp.toPx()))
        }
    }.graphicsLayer {
        val time = phase?.value ?: return@graphicsLayer
        val release = if (hold || swipe) 0.65f else 0.28f
        val press = FastOutSlowInEasing.transform(
            if (time < 0.28f) time / 0.28f else (1f - (time - release) / 0.23f).coerceIn(0f, 1f)
        )
        scaleX = 1f - 0.15f * press
        scaleY = scaleX
        translationY = -6.dp.toPx() * press
        if (swipe) {
            val progress = FastOutSlowInEasing.transform(((time - 0.18f) / 0.5f).coerceIn(0f, 1f))
            translationX = (1f - 2f * progress) * 9.dp.toPx() * press
        }
        if (pointer == PointerType.Mouse) rotationZ = 45f
        if (pointer == PointerType.Stylus || pointer == PointerType.Eraser) rotationZ = 135f
    }.background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(if (keyboard) 22.dp else 24.dp))
    }
}

@Preview
@Composable
private fun GesturePreview() {
    SloukaTheme { AnimatedGestureIcon(PointerType.Touch, animated = false) }
}
