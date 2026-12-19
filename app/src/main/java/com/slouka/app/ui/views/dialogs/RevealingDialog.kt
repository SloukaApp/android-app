package com.slouka.app.ui.views.dialogs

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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.slouka.app.ui.animations.PredictiveBackAnimation
import com.slouka.app.ui.animations.revealContainer
import com.slouka.app.ui.views.cards.WordCardAnchor
import kotlin.math.roundToInt

private const val RevealMillis = 380
private const val CollapseMillis = 320

@Composable
internal fun RevealingDialog(
    anchor: WordCardAnchor?,
    closing: Boolean,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
    modifier: Modifier = Modifier,
    allowDismiss: Boolean = true,
    content: @Composable (Modifier, Boolean) -> Unit
) {
    val finish by rememberUpdatedState(onClosed)
    val canDismiss = allowDismiss && !closing
    Dialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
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
        var opened by rememberSaveable { mutableStateOf(anchor == null) }
        val motion = remember { Animatable(if (opened) 1f else 0f) }
        val fullyOpen by remember { derivedStateOf { motion.value == 1f } }

        PredictiveBackAnimation(
            enabled = positioned && canDismiss,
            progress = motion,
            onDismiss = onDismiss
        )
        LaunchedEffect(positioned, closing) {
            if (positioned) {
                val duration = if (closing) (CollapseMillis * motion.value).roundToInt() else RevealMillis
                motion.animateTo(if (closing) 0f else 1f, tween(duration, easing = FastOutSlowInEasing))
                if (closing) finish() else opened = true
            }
        }

        val source = {
            if (anchor != null && origin.isSpecified) {
                (anchor.currentBounds() ?: anchor.bounds).translate(-origin)
            } else null
        }
        val reveal = if (anchor == null) {
            Modifier.graphicsLayer { alpha = motion.value }.background(background)
        } else {
            Modifier.revealContainer(
                anchor = source,
                shape = anchor.shape,
                container = anchor.color,
                background = background,
                progress = { motion.value }
            )
        }
        Box(
            modifier.fillMaxSize()
                .onGloballyPositioned { origin = it.localToScreen(Offset.Zero) }
                .then(reveal)
        ) {
            val enabled = fullyOpen && canDismiss
            val appearance = Modifier
                .then(if (enabled) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() })
                .graphicsLayer {
                    val fraction = motion.value
                    alpha = ((fraction - 0.35f) / 0.65f).coerceIn(0f, 1f)
                    if (fraction < 1f && !size.isEmpty()) {
                        source()?.let { bounds ->
                            // Keep the full page inside the moving outline without stretching text.
                            val fit = minOf(bounds.width / size.width, bounds.height / size.height)
                            val offset = (bounds.center - size.center) * (1f - fraction)
                            scaleX = lerp(fit, 1f, fraction)
                            scaleY = scaleX
                            translationX = offset.x
                            translationY = offset.y
                        }
                    }
                }
            content(appearance, enabled)
        }
    }
}
