package com.slouka.app.ui.views.cards

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned

@Composable
internal fun CardMenuScrim(
    visible: Boolean,
    onDismiss: () -> Unit,
    cutout: DrawScope.(Path, Offset) -> Unit
) {
    val opacity by animateFloatAsState(if (visible) 0.40f else 0f, tween(180), label = "Card menu dim")
    val dismiss by rememberUpdatedState(onDismiss)
    val drawCutout by rememberUpdatedState(cutout)
    var origin by remember { mutableStateOf(Offset.Unspecified) }
    val scrim = MaterialTheme.colorScheme.scrim

    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { origin = it.localToScreen(Offset.Zero) }
            .then(if (visible) Modifier.pointerInput(Unit) { detectTapGestures { dismiss() } } else Modifier)
            .drawWithCache {
                val outline = Path()
                onDrawBehind {
                    val alpha = opacity
                    if (alpha > 0f) {
                        outline.reset()
                        if (origin.isSpecified) drawCutout(outline, origin)
                        if (outline.isEmpty) drawRect(scrim, alpha = alpha)
                        else clipPath(outline, ClipOp.Difference) { drawRect(scrim, alpha = alpha) }
                    }
                }
            }
    )
}
