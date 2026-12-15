package com.slouka.app.ui.screens.activity

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.slouka.app.R
import com.slouka.app.ui.screens.activity.model.ActivityViewEvent
import com.slouka.app.ui.screens.activity.model.ActivityViewState
import java.util.Locale
import kotlin.math.roundToInt

internal val CalendarPaperShape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 24.dp, bottomEnd = 24.dp)
private val CalendarMargin = 28.dp

@Composable
internal fun ActivityCalendarSheet(state: ActivityViewState, locale: Locale, onEvent: (ActivityViewEvent) -> Unit) {
    val month = state.month ?: return
    val preview = LocalInspectionMode.current
    var settled by remember { mutableStateOf(if (preview) state else null) }
    val previous = settled
    val opening = previous == null
    val backwards = previous?.month?.let { month < it } == true
    val turning = previous?.month != month
    val angle = remember(month) { Animatable(if (backwards) 360f else 0f) }
    val underStack by remember(angle) { derivedStateOf { angle.value >= 180f } }

    LaunchedEffect(state) {
        if (state.isLoading) return@LaunchedEffect
        if (turning) {
            angle.turnCalendarPage(opening, backwards)
        }
        settled = state
    }

    val colors = MaterialTheme.colorScheme
    val cover = lerp(colors.surfaceContainerHighest, colors.primary, 0.12f)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val waiting = state.isLoading && previous != null
    val base = if (waiting || backwards) previous else state
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, bottom = 14.dp)
            .calendarStackMotion(rtl) { angle.value }
            .calendarBinding(colors.surface, colors.outline, colors.outlineVariant)
    ) {
        if (!opening) {
            Surface(
                modifier = Modifier.matchParentSize().offset(y = 12.dp).zIndex(-2f),
                shape = CalendarPaperShape,
                color = cover
            ) {}
        }
        for (layer in 3 downTo 1) {
            Surface(
                modifier = Modifier.matchParentSize().offset(y = (layer * 3).dp).padding(horizontal = layer.dp),
                shape = CalendarPaperShape,
                color = lerp(colors.surfaceContainerHigh, colors.outline, 0.42f - layer * 0.08f),
                shadowElevation = if (layer == 3) 5.dp else 1.dp
            ) {}
        }
        CalendarPage(base, locale, Modifier.fillMaxWidth().clip(CalendarPaperShape).calendarPaperShade()) { event ->
            if (!turning && !state.isLoading) onEvent(event)
        }
        if (waiting) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp).size(16.dp),
                strokeWidth = 2.dp
            )
        } else if (turning) {
            val paper = if (opening) cover else colors.surfaceContainerHighest
            val leaf = Modifier
                .matchParentSize()
                .clearAndSetSemantics {}
                .zIndex(if (underStack) -1f else 1f)
                .calendarPageTurn(rtl, opening, paper) { angle.value }
            if (opening) {
                Surface(modifier = leaf, shape = CalendarPaperShape, color = cover) {
                    ActivityCalendarCover(month.year, state.isLoading)
                }
            } else {
                CalendarPage(if (backwards) state else previous, locale, leaf) {}
            }
        }
    }
}

@Composable
private fun CalendarPage(
    state: ActivityViewState,
    locale: Locale,
    modifier: Modifier,
    onEvent: (ActivityViewEvent) -> Unit
) {
    val month = state.month ?: return
    val colors = MaterialTheme.colorScheme
    Surface(modifier = modifier, shape = CalendarPaperShape, color = colors.surfaceContainerHigh) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceContainerHighest)
                    .padding(start = CalendarMargin, end = 12.dp, top = 4.dp, bottom = 4.dp)
            ) {
                ActivityMonthHeader(
                    month, locale, state.latestMonth?.let { month < it } == true,
                    onPrevious = { onEvent(ActivityViewEvent.PREVIOUS_MONTH) },
                    onNext = { onEvent(ActivityViewEvent.NEXT_MONTH) }
                )
            }
            Column(Modifier.padding(start = CalendarMargin, end = 12.dp)) {
                if (state.error != null) {
                    ActivityStatus(state, Modifier.heightIn(min = 316.dp)) { onEvent(ActivityViewEvent.RETRY) }
                } else {
                    ActivityCalendarView(month, state.calendar, locale)
                    val timezone = state.calendar?.timezone ?: state.summary?.streak?.timezone
                    if (timezone != null) {
                        Text(
                            stringResource(R.string.activity_timezone, timezone.replace('_', ' ')),
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.calendarBinding(paperHole: Color, wire: Color, guide: Color): Modifier = drawWithCache {
    val count = (size.height / 28.dp.toPx()).roundToInt().coerceAtLeast(1)
    val spacing = size.height / count
    val holes = Path()
    val rings = Path()
    val radius = 3.5.dp.toPx()
    val holeX = 10.dp.toPx()
    val marginX = 20.dp.toPx()
    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    val direction = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
    repeat(count) { index ->
        val y = (index + 0.5f) * spacing
        holes.addOval(Rect(Offset(holeX, y), radius))
        rings.moveTo(0f, y + 4.dp.toPx())
        rings.cubicTo(-9.dp.toPx(), y + 4.dp.toPx(), -8.dp.toPx(), y - 6.dp.toPx(), 2.dp.toPx(), y - 6.dp.toPx())
        rings.cubicTo(7.dp.toPx(), y - 6.dp.toPx(), holeX, y - 4.dp.toPx(), holeX, y)
    }
    onDrawWithContent {
        drawContent()
        scale(scaleX = direction, scaleY = 1f) {
            drawLine(guide, Offset(marginX, 0f), Offset(marginX, size.height), 1.dp.toPx())
            drawPath(holes, paperHole)
            drawPath(rings, wire, style = stroke)
        }
    }
}
