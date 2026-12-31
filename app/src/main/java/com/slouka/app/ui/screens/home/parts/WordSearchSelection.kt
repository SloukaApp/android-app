package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.screens.home.model.HomeViewEvent
import com.slouka.app.ui.screens.home.model.WordSearchViewState
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.words.WordCardSelection
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val SearchCardEasing = CubicBezierEasing(0.32f, 0f, 0.2f, 1f)
private val SearchCardPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
private const val SearchCardMotionMillis = 360
private const val SearchCardTiltDegrees = 3f

@Composable
internal fun WordSearchSelection(
    search: WordSearchViewState,
    onResultSelected: (Int) -> Unit,
    onOpenWord: (HomeViewEvent.OpenWord) -> Unit,
    onAdd: (WordCardSelection, WordCardAnchor?) -> Unit,
    results: @Composable (indicatorPosition: State<Float>) -> Unit
) {
    val selection = updateTransition(search.selectedIndex, label = "dictionary_card")
    val animatedIndex by selection.animateFloat(
        transitionSpec = { tween(SearchCardMotionMillis, easing = SearchCardEasing) },
        label = "dictionary_card_index"
    ) { it.toFloat() }
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val dispatchSelection by rememberUpdatedState(onResultSelected)
    val scope = rememberCoroutineScope()
    var draggedIndex by remember { mutableIntStateOf(search.selectedIndex) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var viewportWidth by remember { mutableIntStateOf(0) }
    var returnMotion by remember { mutableStateOf<Job?>(null) }
    val adjacentPreview by remember(search.selectedIndex, search.results.size, isLtr) {
        derivedStateOf {
            if (draggedIndex == search.selectedIndex && dragOffset != 0f) {
                adjacentWordIndex(draggedIndex, dragOffset < 0f, isLtr).takeIf { it in search.results.indices }
            } else null
        }
    }
    val indicatorPosition = remember(search.results.size, isLtr) {
        derivedStateOf {
            val start = selection.currentState
            val end = selection.targetState
            val adjacent = adjacentWordIndex(start, dragOffset < 0f, isLtr)
            if (draggedIndex == start && viewportWidth > 0 && adjacent in search.results.indices) {
                val dragProgress = abs(dragOffset) / viewportWidth
                val remaining = if (start == end) 1f else ((end - animatedIndex) / (end - start)).coerceIn(0f, 1f)
                animatedIndex + (adjacent - start) * dragProgress * remaining
            } else animatedIndex
        }
    }

    LaunchedEffect(search.selectedIndex) {
        returnMotion?.cancel()
    }
    LaunchedEffect(selection.currentState) {
        if (draggedIndex != selection.currentState) {
            draggedIndex = selection.currentState
            dragOffset = 0f
        }
    }

    fun returnToCenter() {
        returnMotion?.cancel()
        returnMotion = scope.launch {
            animate(dragOffset, 0f, animationSpec = tween(240, easing = SearchCardEasing)) { value, _ ->
                dragOffset = value
            }
        }
    }

    val canDrag = !selection.isRunning
    WordSearchPanes(
        total = search.total,
        results = { results(indicatorPosition) },
        cardModifier = Modifier.fillMaxWidth().clipToBounds().onSizeChanged { viewportWidth = it.width }
            .pointerInput(search.selectedIndex, search.results.size, isLtr, canDrag) {
                if (!canDrag) return@pointerInput
                val threshold = 48.dp.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { returnMotion?.cancel() },
                    onDragCancel = { returnToCenter() },
                    onDragEnd = {
                        val adjacent = adjacentWordIndex(search.selectedIndex, dragOffset < 0f, isLtr)
                        if (abs(dragOffset) >= threshold && adjacent in search.results.indices) {
                            dispatchSelection(adjacent)
                        } else {
                            returnToCenter()
                        }
                    }
                ) { _, dragAmount ->
                    val width = size.width.toFloat()
                    dragOffset = (dragOffset + dragAmount).coerceIn(-width, width)
                }
            }
    ) { maxCardHeight ->
        selection.AnimatedContent(
            modifier = Modifier.fillMaxWidth(),
            transitionSpec = {
                val direction = if (targetState > initialState) SlideDirection.Start else SlideDirection.End
                val motion = tween<IntOffset>(SearchCardMotionMillis, easing = SearchCardEasing)
                val releaseOffset = if (initialState == draggedIndex) dragOffset.roundToInt() else 0
                val previewOffset = releaseOffset.takeIf {
                    it != 0 && targetState == adjacentWordIndex(initialState, it < 0, isLtr)
                } ?: 0
                slideIntoContainer(direction, motion) { offset -> offset + previewOffset } togetherWith
                    slideOutOfContainer(direction, motion) { offset -> offset - releaseOffset }
            }
        ) { index ->
            val movesLeft = (selection.targetState > selection.currentState) == isLtr
            val tilt = if (movesLeft) -SearchCardTiltDegrees else SearchCardTiltDegrees
            val angle by transition.animateFloat(
                transitionSpec = { tween(SearchCardMotionMillis, easing = SearchCardEasing) },
                label = "dictionary_card_tilt"
            ) { state ->
                when (state) {
                    EnterExitState.PreEnter -> -tilt
                    EnterExitState.Visible -> 0f
                    EnterExitState.PostExit -> tilt
                }
            }
            val result = search.results[index]
            WordSearchCard(
                result = result,
                maxHeight = maxCardHeight,
                detail = search.detail.takeIf { index == search.selectedIndex },
                onOpenWord = { if (index == search.selectedIndex && canDrag) onOpenWord(it) },
                onAdd = if (index == search.selectedIndex && canDrag) {
                    { card, anchor -> if (dragOffset == 0f) onAdd(card, anchor) }
                } else null,
                modifier = Modifier.padding(SearchCardPadding).graphicsLayer {
                    translationX = if (index == draggedIndex) dragOffset else 0f
                    rotationZ = angle
                }
            )
        }

        adjacentPreview?.let { index ->
            val entersFromRight = (index > draggedIndex) == isLtr
            Box(Modifier.matchParentSize().clearAndSetSemantics { hideFromAccessibility() }) {
                WordSearchCard(
                    result = search.results[index],
                    maxHeight = maxCardHeight,
                    onAdd = null,
                    modifier = Modifier.wrapContentHeight(Alignment.Top, unbounded = true).graphicsLayer {
                        translationX = dragOffset + if (entersFromRight) size.width else -size.width
                        rotationZ = if (entersFromRight) SearchCardTiltDegrees else -SearchCardTiltDegrees
                    }.padding(SearchCardPadding)
                )
            }
        }
    }
}

private fun adjacentWordIndex(index: Int, movesLeft: Boolean, isLtr: Boolean): Int =
    index + if (movesLeft == isLtr) 1 else -1
