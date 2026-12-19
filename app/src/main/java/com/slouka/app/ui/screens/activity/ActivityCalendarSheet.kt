package com.slouka.app.ui.screens.activity

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.hints.FeatureHint
import com.slouka.app.ui.hints.InlineHint
import com.slouka.app.ui.hints.LocalHints
import com.slouka.app.ui.screens.activity.model.ActivityViewEvent
import com.slouka.app.ui.screens.activity.model.ActivityViewState
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private val CalendarCardShape = RoundedCornerShape(20.dp)

@Composable
internal fun ActivityCalendarSheet(
    state: ActivityViewState,
    locale: Locale,
    onEvent: (ActivityViewEvent) -> Unit,
    enabled: Boolean
) {
    val month = state.month ?: return
    val hints = LocalHints.current
    val latest by rememberUpdatedState(state)
    val preview = LocalInspectionMode.current
    var settled by remember { mutableStateOf(if (preview) state else null) }
    val previous = settled
    val reveal = remember(previous?.month) { Animatable(if (preview) 1f else 0f) }
    val changing = previous?.month != month
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val windowWidth = LocalWindowInfo.current.containerSize.width
    val margin = with(LocalDensity.current) { 24.dp.toPx() }
    var distance by remember(windowWidth, rtl) { mutableFloatStateOf(windowWidth + margin) }
    // The outgoing layer can still draw after settling. Keep its final offset until it leaves composition.
    var slide by remember(previous?.month) { mutableFloatStateOf(0f) }
    var returning by remember { mutableStateOf(false) }
    val dragStep by remember(previous?.month) { derivedStateOf { slide.compareTo(0f) } }

    // Positive motion removes the top card. Negative motion brings a newer month onto the stack.
    val removing = if (changing) previous?.month?.let { month < it } == true else dragStep > 0
    val incoming = if (changing) !removing else dragStep < 0
    val adjacent = remember(state, changing, dragStep) {
        if (changing || dragStep == 0) null
        else month.shift(-dragStep)?.let(state::forMonth)
    }
    val top = if (removing) previous ?: state else adjacent ?: state
    val bottom = when {
        removing -> adjacent ?: state
        incoming -> previous
        else -> null
    }

    SideEffect {
        if (!changing && settled != state) settled = state
    }
    LaunchedEffect(month) {
        if (!changing) return@LaunchedEffect
        val duration = (360 * (1f - abs(slide))).roundToInt().coerceAtLeast(120)
        animate(slide, if (removing) 1f else -1f, animationSpec = tween(duration, easing = FastOutSlowInEasing)) { value, _ ->
            slide = value
        }
        settled = latest
    }

    val canGoBack = month.shift(-1) != null
    val canGoNext = state.latestMonth?.let { month < it } == true
    val interactive = !changing && !returning
    val drag = rememberDraggableState { delta ->
        val start = if (canGoNext) -1f else 0f
        val end = if (canGoBack) 1f else 0f
        slide = (slide + delta / distance).coerceIn(start, end)
    }
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .onGloballyPositioned {
                val left = it.positionInWindow().x
                distance = margin + if (rtl) left + it.size.width else windowWidth - left
            }
            .draggable(
                state = drag,
                orientation = Orientation.Horizontal,
                reverseDirection = rtl,
                enabled = enabled && interactive,
                onDragStopped = { velocity ->
                    val committed = abs(slide) >= 0.2f || (abs(slide) >= 0.04f && velocity * dragStep > distance * 1.5f)
                    if (committed) hints?.discover(FeatureHint.CALENDAR_SWIPE)
                    when {
                        committed && slide > 0f -> onEvent(ActivityViewEvent.PREVIOUS_MONTH)
                        committed && slide < 0f -> onEvent(ActivityViewEvent.NEXT_MONTH)
                        slide != 0f -> {
                            returning = true
                            try {
                                animate(slide, 0f, animationSpec = tween(210)) { value, _ -> slide = value }
                            } finally {
                                returning = false
                            }
                        }
                    }
                }
            )
    ) {
        for (depth in 2 downTo 1) {
            Surface(
                modifier = Modifier.matchParentSize().offset(y = (depth * 5).dp).padding(horizontal = (depth * 8).dp),
                shape = CalendarCardShape,
                color = lerp(colors.surfaceContainerHigh, colors.outline, if (depth == 1) 0.32f else 0.18f)
            ) {}
        }
        if (bottom != null) {
            key(bottom.month) {
                CalendarCard(
                    bottom, locale, reveal.takeIf { bottom.month == previous?.month },
                    Modifier.fillMaxWidth().clearAndSetSemantics { hideFromAccessibility() }.graphicsLayer {
                        val depth = if (removing) 1f - slide.coerceAtLeast(0f) else -slide.coerceAtMost(0f)
                        scaleX = 1f - 0.04f * depth
                        scaleY = scaleX
                        translationY = 5.dp.toPx() * depth
                    }
                ) {}
            }
        }
        key(top.month) {
            CalendarCard(
                top, locale, reveal.takeIf { top.month == previous?.month },
                Modifier.fillMaxWidth().graphicsLayer {
                    val fraction = if (incoming) 1f + slide.coerceAtMost(0f) else slide.coerceAtLeast(0f)
                    val direction = if (rtl) -1f else 1f
                    val lift = sin(fraction * PI).toFloat()
                    translationX = direction * distance * fraction
                    translationY = -6.dp.toPx() * lift
                    rotationZ = direction * 3f * fraction
                    shape = CalendarCardShape
                    shadowElevation = 6.dp.toPx() * lift
                },
                showHint = interactive && state.calendar != null && state.error == null
            ) { event ->
                if (interactive && slide == 0f) onEvent(event)
            }
        }
    }
}

@Composable
internal fun ActivityTimezone(state: ActivityViewState) {
    val colors = MaterialTheme.colorScheme
    val timezone = state.calendar?.timezone ?: state.summary?.streak?.timezone
    if (timezone != null) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.activity_timezone, timezone.replace('_', ' ')),
                modifier = Modifier.weight(1f),
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall
            )
            if (state.isLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun CalendarCard(
    state: ActivityViewState,
    locale: Locale,
    reveal: Animatable<Float, AnimationVector1D>?,
    modifier: Modifier,
    showHint: Boolean = false,
    onEvent: (ActivityViewEvent) -> Unit
) {
    val month = state.month ?: return
    Surface(
        modifier = modifier,
        shape = CalendarCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 2.dp
    ) {
        Column {
            Box(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                ActivityMonthHeader(
                    month, locale, state.latestMonth?.let { month < it } == true,
                    onPrevious = { onEvent(ActivityViewEvent.PREVIOUS_MONTH) },
                    onNext = { onEvent(ActivityViewEvent.NEXT_MONTH) }
                )
            }
            Box(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                if (state.error != null) {
                    ActivityStatus(state, Modifier.heightIn(min = 336.dp)) { onEvent(ActivityViewEvent.RETRY) }
                } else {
                    ActivityCalendarView(month, state.calendar, locale, reveal)
                }
            }
            if (showHint) {
                InlineHint(FeatureHint.CALENDAR_SWIPE, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp))
            }
        }
    }
}
