package com.slouka.app.ui.views.cards

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import com.slouka.app.ui.animations.visibleBoundsOnScreen

private val WordCardAnchorShape = RoundedCornerShape(WordCardCornerRadius)

internal class WordCardAnchor(
    val bounds: Rect,
    val color: Color,
    val shape: RoundedCornerShape,
    private val coordinates: LayoutCoordinates
) {
    fun currentBounds(): Rect? = this.coordinates.visibleBoundsOnScreen()
}

internal fun LayoutCoordinates.wordCardAnchor(
    color: Color,
    shape: RoundedCornerShape = WordCardAnchorShape
): WordCardAnchor? = this.visibleBoundsOnScreen()?.let { WordCardAnchor(it, color, shape, this) }
