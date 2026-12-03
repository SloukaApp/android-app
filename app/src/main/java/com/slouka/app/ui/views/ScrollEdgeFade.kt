package com.slouka.app.ui.views

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal fun Modifier.fadeScrollEdges(scroll: ScrollState, background: Color): Modifier = fadeScrollEdges(
    background = background,
    distanceAbove = { scroll.value.toFloat() },
    distanceBelow = { (scroll.maxValue - scroll.value).toFloat() }
)

internal fun Modifier.fadeScrollEdges(listState: LazyListState, background: Color): Modifier = fadeScrollEdges(
    background = background,
    distanceAbove = {
        when {
            !listState.canScrollBackward -> 0f
            listState.firstVisibleItemIndex == 0 -> listState.firstVisibleItemScrollOffset.toFloat()
            else -> Float.POSITIVE_INFINITY
        }
    },
    distanceBelow = {
        val layout = listState.layoutInfo
        val lastItem = layout.visibleItemsInfo.lastOrNull()
        when {
            !listState.canScrollForward || lastItem == null -> 0f
            lastItem.index < layout.totalItemsCount - 1 -> Float.POSITIVE_INFINITY
            else -> (lastItem.offset + lastItem.size + layout.afterContentPadding - layout.viewportEndOffset).toFloat()
        }
    }
)

private fun Modifier.fadeScrollEdges(
    background: Color,
    distanceAbove: () -> Float,
    distanceBelow: () -> Float
): Modifier = drawWithCache {
    val fadeHeight = minOf(20.dp.toPx(), size.height / 2f)
    if (fadeHeight <= 0f) return@drawWithCache onDrawWithContent { drawContent() }

    val fadeSize = Size(size.width, fadeHeight)
    val transparent = background.copy(alpha = 0f)
    val bottom = size.height - fadeHeight
    val topFade = Brush.verticalGradient(listOf(background, transparent), endY = fadeHeight)
    val bottomFade = Brush.verticalGradient(listOf(transparent, background), startY = bottom, endY = size.height)

    onDrawWithContent {
        drawContent()
        val topAlpha = (distanceAbove() / fadeHeight).coerceIn(0f, 1f)
        val bottomAlpha = (distanceBelow() / fadeHeight).coerceIn(0f, 1f)
        if (topAlpha > 0f) drawRect(topFade, size = fadeSize, alpha = topAlpha)
        if (bottomAlpha > 0f) {
            drawRect(bottomFade, topLeft = Offset(0f, bottom), size = fadeSize, alpha = bottomAlpha)
        }
    }
}
