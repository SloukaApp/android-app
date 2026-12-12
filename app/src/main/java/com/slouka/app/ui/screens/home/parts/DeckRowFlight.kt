package com.slouka.app.ui.screens.home.parts

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.sin

internal fun Modifier.deckRowFlight(
    motion: DeckStackMotion?,
    index: Int,
    layoutDirection: LayoutDirection,
    rowCenter: () -> Offset
): Modifier = if (motion == null) this else this.graphicsLayer {
    val progress = motion.rowProgress(index)
    val source = motion.anchor.front
    val center = rowCenter()
    alpha = if (center.isSpecified || motion.isReturning) (progress * 5f).coerceAtMost(1f) else 0f
    if (center.isSpecified && size.width > 0f && size.height > 0f) {
        val side = if ((motion.rowOrder(index) % 2 == 0) == (layoutDirection == LayoutDirection.Ltr)) -1f else 1f
        val arc = sin(progress * PI).toFloat()
        val lift = DeckCardLift.toPx() * motion.coverLift
        translationX = (source.center.x - center.x) * (1f - progress) + side * 16.dp.toPx() * arc
        translationY = (source.center.y - center.y - lift) * (1f - progress) - 24.dp.toPx() * arc
        rotationZ = side * 6f * arc
        scaleX = lerp((0.94f * source.width / size.width).coerceIn(0.5f, 1.15f), 1f, progress)
        scaleY = lerp((0.9f * source.height / size.height).coerceIn(0.5f, 1.35f), 1f, progress)
    }
}

internal fun Modifier.deckRowTextMotion(motion: DeckStackMotion?, index: Int): Modifier =
    if (motion == null) this else this.graphicsLayer {
        alpha = ((motion.rowProgress(index) - 0.58f) / 0.37f).coerceIn(0f, 1f)
    }
