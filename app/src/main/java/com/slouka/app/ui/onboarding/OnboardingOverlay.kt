package com.slouka.app.ui.onboarding

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.hints.FeatureHint
import com.slouka.app.ui.hints.LocalHints
import com.slouka.app.ui.views.decos.AnimatedGestureIcon
import kotlin.math.roundToInt

@Composable
internal fun OnboardingOverlay(
    target: OnboardingTarget,
    blockOutside: Boolean = false,
    onNext: (() -> Unit)? = null
) {
    val tour = LocalOnboarding.current ?: return
    val animated = tour.animated.value
    var origin by remember { mutableStateOf<Offset?>(null) }
    var safeOrigin by remember { mutableStateOf(Offset.Zero) }
    val bounds = tour.anchors[target]
    val destination = if (origin != null && bounds != null) bounds.translate(-checkNotNull(origin)) else null
    val colors = MaterialTheme.colorScheme
    val entrance = remember { Animatable(if (animated) 0f else 1f) }
    val focus = remember { Animatable(Rect.Zero, Rect.VectorConverter) }
    var hidden by remember(target) { mutableStateOf(false) }
    if (hidden) return
    val hints = LocalHints.current
    LaunchedEffect(target, destination != null) {
        if (target == OnboardingTarget.ADD && destination != null) hints?.discover(FeatureHint.SEARCH_SWIPE)
    }
    LaunchedEffect(destination, animated) {
        if (destination == null) return@LaunchedEffect
        if (focus.value == Rect.Zero || !animated) focus.snapTo(destination)
        else focus.animateTo(destination, tween(340))
    }
    LaunchedEffect(destination != null) {
        if (destination != null) entrance.animateTo(1f, tween(if (animated) 240 else 0))
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned {
        origin = it.localToScreen(Offset.Zero)
    }.graphicsLayer { alpha = entrance.value }) {
        if (destination == null || focus.value.isEmpty) return@Box
        val area = focus.value
        Canvas(Modifier.fillMaxSize()) {
            val inset = 2.dp.toPx()
            val cutout = area.inflate(5.dp.toPx()).intersect(Rect(inset, inset, size.width - inset, size.height - inset))
            if (cutout.isEmpty) return@Canvas
            val radius = CornerRadius(minOf(25.dp.toPx(), cutout.height / 2f, cutout.width / 2f))
            val mask = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                addRoundRect(RoundRect(cutout, radius))
            }
            drawPath(mask, Color.Black.copy(alpha = 0.69f))
            drawRoundRect(colors.primary, cutout.topLeft, cutout.size, radius, style = Stroke(2.dp.toPx()))
        }
        if (blockOutside) OutsideShield(destination)
        Layout(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .onGloballyPositioned { safeOrigin = it.localToScreen(Offset.Zero) - checkNotNull(origin) },
            content = {
                TourTip(target, animated, tour.state.value.hasDecks, onSkip = { tour.dispatch(OnboardingViewEvent.Done) }) {
                    if (onNext == null) hidden = true else onNext()
                }
                AnimatedGestureIcon(tour.pointer, animated)
            }
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val rect = area.translate(-safeOrigin)
            val edge = 12.dp.roundToPx().coerceAtMost(minOf(width, height) / 4)
            val gap = 56.dp.roundToPx()
            val roomRight = width - rect.right.roundToInt()
            val roomLeft = rect.left.roundToInt()
            val roomTop = rect.top.roundToInt()
            val roomBottom = height - rect.bottom.roundToInt()
            val side = width >= 580.dp.roundToPx() && maxOf(roomLeft, roomRight) >= 348.dp.roundToPx()
            val right = roomRight >= roomLeft
            val below = roomBottom > roomTop
            val available = if (side) maxOf(roomLeft, roomRight) else maxOf(roomTop, roomBottom)
            val space = available - gap - edge
            val maxWidth = minOf(344.dp.roundToPx(), width - 2 * edge, if (side) space else width)
            val maxHeight = height - 2 * edge
            val fits = side || space >= 140.dp.roundToPx()
            val tip = measurables[0].measure(Constraints.fixedWidth(maxWidth).copy(
                maxHeight = if (!side && fits) minOf(space, maxHeight) else maxHeight
            ))
            val pointer = measurables[1].measure(Constraints())
            val x = when {
                !side -> (rect.center.x - tip.width / 2).roundToInt()
                right -> rect.right.roundToInt() + gap
                else -> roomLeft - gap - tip.width
            }
            val y = when {
                side -> (rect.center.y - tip.height / 2).roundToInt()
                below -> rect.bottom.roundToInt() + gap
                else -> roomTop - gap - tip.height
            }
            val px = when {
                !side -> rect.center.x
                right -> rect.right + gap / 2
                else -> rect.left - gap / 2
            }
            val py = when {
                side -> rect.center.y
                below -> rect.bottom + gap / 2
                else -> rect.top - gap / 2
            }
            layout(width, height) {
                tip.place(x.coerceIn(edge, width - edge - tip.width), y.coerceIn(edge, height - edge - tip.height))
                if (fits) pointer.placeWithLayer(
                    (px - pointer.width / 2).roundToInt().coerceIn(0, (width - pointer.width).coerceAtLeast(0)),
                    (py - pointer.height / 2).roundToInt().coerceIn(0, (height - pointer.height).coerceAtLeast(0))
                ) {
                    rotationZ = when {
                        tour.pointer == PointerType.Unknown -> 0f
                        side && right -> -90f
                        side -> 90f
                        below -> 0f
                        else -> 180f
                    }
                }
            }
        }
    }
}

// Leave a real hit-test opening so the highlighted control keeps its normal gestures and semantics.
@Composable
private fun OutsideShield(target: Rect) {
    Layout(content = {
        repeat(4) { Box(Modifier.pointerInput(Unit) { detectTapGestures {} }) }
    }, modifier = Modifier.fillMaxSize()) { children, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val top = target.top.toInt().coerceIn(0, h)
        val bottom = target.bottom.toInt().coerceIn(top, h)
        val left = target.left.toInt().coerceIn(0, w)
        val right = target.right.toInt().coerceIn(left, w)
        val above = children[0].measure(Constraints.fixed(w, top))
        val below = children[1].measure(Constraints.fixed(w, h - bottom))
        val start = children[2].measure(Constraints.fixed(left, bottom - top))
        val end = children[3].measure(Constraints.fixed(w - right, bottom - top))
        layout(w, h) {
            above.place(0, 0)
            below.place(0, bottom)
            start.place(0, top)
            end.place(right, top)
        }
    }
}

@Composable
private fun TourTip(target: OnboardingTarget, animated: Boolean, hasDecks: Boolean, onSkip: () -> Unit, onNext: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainerHigh,
        shadowElevation = 6.dp,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, top = 8.dp, end = 12.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.tour_progress, target.chapter + 1, 5),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onSkip) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.tour_skip), modifier = Modifier.size(20.dp))
                }
            }
            Crossfade(target, animationSpec = tween(if (animated) 180 else 0), label = "tour_hint") { step ->
                Column(Modifier.padding(end = 8.dp)) {
                    Text(stringResource(step.title), style = MaterialTheme.typography.titleLarge)
                    val description = if (step == OnboardingTarget.PRACTICE && !hasDecks) {
                        R.string.tour_practice_empty
                    } else step.description
                    Text(stringResource(description), modifier = Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(5) { i ->
                    val width by animateFloatAsState(if (i == target.chapter) 22f else 6f,
                        tween(if (animated) 220 else 0), label = "tour_dot")
                    Surface(
                        modifier = Modifier.size(width.dp, 6.dp),
                        shape = CircleShape,
                        color = if (i <= target.chapter) colors.primary else colors.outlineVariant
                    ) {}
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = onNext) { Text(stringResource(R.string.tour_next)) }
            }
        }
    }
}
