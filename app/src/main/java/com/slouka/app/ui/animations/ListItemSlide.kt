package com.slouka.app.ui.animations

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first

private val ListItemSlideMotion = tween<Float>(360, easing = FastOutSlowInEasing)

@Composable
internal fun rememberListItemInsertion(
    listState: LazyListState,
    id: String?,
    index: Int,
    ready: Boolean,
    onFinished: (String) -> Unit
): Modifier {
    val progress = remember(listState, id) { Animatable(0f) }
    val finish by rememberUpdatedState(onFinished)
    LaunchedEffect(listState, id, index, ready) {
        if (id != null && ready) {
            if (index >= 0) {
                snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > index }
                listState.animateScrollToItem(index)
                progress.animateTo(1f, ListItemSlideMotion)
            }
            finish(id)
        }
    }

    return listItemSlide { 1f - progress.value }
}

@Composable
internal fun rememberListItemDeparture(
    listState: LazyListState,
    id: String?,
    visible: Boolean,
    onFinished: (String) -> Unit
): Modifier {
    val progress = remember(listState, id) { Animatable(0f) }
    val finish by rememberUpdatedState(onFinished)
    LaunchedEffect(listState, id, visible) {
        if (id != null) {
            if (visible && listState.layoutInfo.visibleItemsInfo.any { it.key == id }) {
                progress.animateTo(1f, ListItemSlideMotion)
            }
            finish(id)
        }
    }

    return listItemSlide { progress.value }
}

@Composable
private fun listItemSlide(offsetFraction: () -> Float): Modifier {
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    return Modifier.graphicsLayer {
        translationX = (size.width + 16.dp.toPx()) * offsetFraction() * direction
    }
}
