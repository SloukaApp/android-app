package com.slouka.app.ui.animations

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

internal fun Modifier.revealContainer(
    anchor: () -> Rect?,
    shape: RoundedCornerShape,
    container: Color,
    background: Color,
    progress: () -> Float,
    containerAlpha: (Float) -> Float = { 1f },
    targetRadius: Dp = 0.dp
): Modifier = drawWithCache {
    val outline = Path()
    onDrawWithContent {
        val fraction = progress()
        if (fraction == 1f && targetRadius == 0.dp) {
            drawRect(background)
            drawContent()
        } else if (fraction > 0f) {
            val start = if (fraction == 1f) Rect(Offset.Zero, size) else anchor() ?: return@onDrawWithContent
            val frame = Rect(
                left = lerp(start.left, 0f, fraction),
                top = lerp(start.top, 0f, fraction),
                right = lerp(start.right, size.width, fraction),
                bottom = lerp(start.bottom, size.height, fraction)
            )
            val top = CornerRadius(lerp(shape.topStart.toPx(start.size, this), targetRadius.toPx(), fraction))
            val bottom = CornerRadius(lerp(shape.bottomStart.toPx(start.size, this), targetRadius.toPx(), fraction))
            outline.reset()
            outline.addRoundRect(RoundRect(frame, top, top, bottom, bottom))
            clipPath(outline) {
                drawRect(
                    color = lerpColor(container, background, fraction),
                    topLeft = frame.topLeft,
                    size = frame.size,
                    alpha = containerAlpha(fraction)
                )
                this@onDrawWithContent.drawContent()
            }
        }
    }
}

internal fun LayoutCoordinates.visibleBoundsOnScreen(): Rect? {
    if (!this.isAttached) return null
    val origin = this.localToScreen(Offset.Zero)
    if (!origin.isSpecified) return null
    return this.boundsInWindow().takeUnless { it.isEmpty }?.translate(origin - this.positionInWindow())
}
