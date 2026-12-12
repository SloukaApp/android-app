package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.slouka.app.R
import kotlin.math.hypot

@Composable
internal fun StreakCelebration(
    motion: StreakCelebrationMotion,
    indicatorLayer: GraphicsLayer,
    days: Int,
    indicatorOrigin: Offset,
    labelCenter: Offset,
    animateFlame: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cutout = remember { Path() }
    val finish by rememberUpdatedState(onFinished)
    val scrim = MaterialTheme.colorScheme.scrim.copy(alpha = 0.78f)
    val description = pluralStringResource(R.plurals.streak_days, days, days)

    LaunchedEffect(motion) {
        motion.play(animateFlame)
        finish()
    }

    Canvas(
        modifier.clearAndSetSemantics { contentDescription = description }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            }
    ) {
        val fraction = motion.aperture
        if (fraction == 0f) {
            drawRect(scrim)
        } else if (fraction < 1f) {
            val width = maxOf(labelCenter.x, size.width - labelCenter.x)
            val height = maxOf(labelCenter.y, size.height - labelCenter.y)
            val radius = hypot(width, height)
            cutout.reset()
            cutout.addOval(Rect(labelCenter, (radius + 1f) * fraction))
            clipPath(cutout, ClipOp.Difference) { drawRect(scrim) }
        }
        translate(indicatorOrigin.x, indicatorOrigin.y) {
            drawLayer(indicatorLayer)
        }
    }
}
