package com.slouka.app.ui.views

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp

internal fun Modifier.fadeScrollEdges(scroll: ScrollState, background: Color): Modifier = fadeScrollEdges(
    background = background,
    drawTop = { brush, area -> drawTopFade(brush, area, scroll.value.toFloat()) },
    distanceBelow = { (scroll.maxValue - scroll.value).toFloat() }
)

internal fun Modifier.fadeScrollEdges(
    listState: LazyListState,
    background: Color,
    stickyHeaderType: Any? = null
): Modifier = fadeScrollEdges(
    background = background,
    drawTop = top@{ brush, area ->
        if (!listState.canScrollBackward) return@top
        val layout = listState.layoutInfo
        val header = stickyHeaderType?.let { type ->
            layout.visibleItemsInfo.firstOrNull {
                it.contentType == type && it.offset == layout.viewportStartOffset
            } ?: return@top
        }
        val distance = when {
            listState.firstVisibleItemIndex > (header?.index ?: 0) -> Float.POSITIVE_INFINITY
            else -> listState.firstVisibleItemScrollOffset.toFloat()
        }
        if (header == null) {
            drawTopFade(brush, area, distance)
        } else {
            // Keep the next title clear while it pushes the pinned header away.
            val next = layout.visibleItemsInfo.firstOrNull {
                it.index > header.index && it.contentType == stickyHeaderType
            }
            val room = (next?.offset ?: layout.viewportEndOffset) - header.offset - header.size
            translate(top = header.size.toFloat()) {
                drawTopFade(brush, area, distance, room.toFloat())
            }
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

private fun DrawScope.drawTopFade(brush: Brush, area: Size, distance: Float, room: Float = area.height) {
    val alpha = (distance / area.height).coerceIn(0f, 1f)
    if (alpha > 0f && room > 0f) {
        drawRect(brush, size = Size(area.width, minOf(area.height, room)), alpha = alpha)
    }
}

private fun Modifier.fadeScrollEdges(
    background: Color,
    drawTop: DrawScope.(Brush, Size) -> Unit,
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
        drawTop(topFade, fadeSize)
        val bottomAlpha = (distanceBelow() / fadeHeight).coerceIn(0f, 1f)
        if (bottomAlpha > 0f) {
            drawRect(bottomFade, topLeft = Offset(0f, bottom), size = fadeSize, alpha = bottomAlpha)
        }
    }
}
