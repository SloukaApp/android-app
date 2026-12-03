package com.slouka.app.ui.views.cards

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

internal val WordCardCornerRadius = 24.dp

internal class WordCardShape(
    private val source: RoundedCornerShape? = null,
    private val progress: Float = 1f
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        if (progress == 0f && source != null) return source.createOutline(size, layoutDirection, density)

        val isLtr = layoutDirection == LayoutDirection.Ltr
        val radius = WordCardCornerRadius.toPx()
        fun corner(sourceCorner: CornerSize?) = CornerRadius(
            lerp(sourceCorner?.toPx(size, density) ?: radius, radius, progress)
        )
        val rect = RoundRect(
            rect = Rect(Offset.Zero, size),
            topLeft = corner(if (isLtr) source?.topStart else source?.topEnd),
            topRight = corner(if (isLtr) source?.topEnd else source?.topStart),
            bottomRight = corner(if (isLtr) source?.bottomEnd else source?.bottomStart),
            bottomLeft = corner(if (isLtr) source?.bottomStart else source?.bottomEnd)
        )
        val holeProgress = ((progress - 0.44f) / 0.38f).coerceIn(0f, 1f)
        if (holeProgress == 0f) return Outline.Rounded(rect)

        val inset = 18.dp.toPx()
        val x = if (isLtr) inset else size.width - inset
        val card = Path().apply {
            fillType = PathFillType.EvenOdd
            addRoundRect(rect)
            addOval(Rect(center = Offset(x, 20.dp.toPx()), radius = 4.dp.toPx() * holeProgress))
        }
        Outline.Generic(card)
    }
}
