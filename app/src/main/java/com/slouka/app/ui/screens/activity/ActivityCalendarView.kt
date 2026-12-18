package com.slouka.app.ui.screens.activity

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slouka.app.R
import com.slouka.app.stats.ActivityCalendar
import com.slouka.app.stats.ActivityMonth
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.screens.activity.model.ActivityDayState
import com.slouka.app.ui.theme.emphasized
import com.slouka.app.ui.theme.headword
import com.slouka.app.ui.theme.tabular
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun ActivityMonthHeader(
    month: ActivityMonth,
    locale: Locale,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val title = remember(month, locale) {
        val calendar = month.calendar()
        SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale, "yLLLL"), locale).apply {
            timeZone = calendar.timeZone
        }.format(calendar.time)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious, enabled = month.shift(-1) != null) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.activity_previous_month))
        }
        Text(title, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge.headword.emphasized)
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, stringResource(R.string.activity_next_month))
        }
    }
}

@Composable
internal fun ActivityCalendarView(
    month: ActivityMonth,
    calendar: ActivityCalendar?,
    locale: Locale,
    reveal: Animatable<Float, AnimationVector1D>?
) {
    val firstWeekday = remember(locale) { Calendar.getInstance(locale).firstDayOfWeek }
    val compact = currentAppWindowInfo().compactHeight
    val weeks = remember(month, calendar, locale, firstWeekday) {
        ActivityDayState.weeks(month, calendar, locale, firstWeekday)
    }
    val motion = remember(weeks) { ActivityCalendarReveal(weeks.sumOf { week -> week.count { it.inMonth && it.active } }) }
    LaunchedEffect(reveal, calendar != null) {
        if (reveal == null || calendar == null || reveal.value >= 1f) return@LaunchedEffect
        val remaining = (motion.duration * (1f - reveal.value)).roundToInt()
        reveal.animateTo(1f, tween(remaining, easing = LinearEasing))
    }
    Column {
        ActivityWeekdays(locale, compact)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        weeks.forEach { week ->
            ActivityWeek(week, compact) { index -> motion.opacity(index, reveal?.value ?: 0f) }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ActivityMonthCount { motion.count(reveal?.value ?: 0f) }
    }
}

@Composable
internal fun ActivityWeekdays(locale: Locale, compact: Boolean = false) {
    val firstWeekday = remember(locale) { Calendar.getInstance(locale).firstDayOfWeek }
    val weekdays = remember(locale, firstWeekday) {
        val names = DateFormatSymbols(locale).shortWeekdays
        List(7) { names[(firstWeekday - 1 + it) % 7 + 1].uppercase(locale) }
    }
    Row(Modifier.fillMaxWidth()) {
        weekdays.forEach { day ->
            Text(
                day, Modifier.weight(1f).padding(vertical = if (compact) 4.dp else 10.dp), textAlign = TextAlign.Center,
                maxLines = 1, style = MaterialTheme.typography.labelMedium, letterSpacing = 0.8.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
internal fun ActivityWeek(
    week: List<ActivityDayState>,
    compact: Boolean = false,
    opacity: (Int) -> Float = { 1f }
) {
    Row(Modifier.fillMaxWidth().padding(vertical = if (compact) 1.dp else 3.dp)) {
        week.forEachIndexed { column, day ->
            ActivityDay(
                day = day,
                previous = week.getOrNull(column - 1)?.takeIf { it.active },
                next = week.getOrNull(column + 1)?.takeIf { it.active },
                modifier = Modifier.weight(1f).heightIn(min = if (compact) 24.dp else 36.dp),
                opacity = opacity
            )
        }
    }
}

@Composable
private fun ActivityMonthCount(count: () -> Int) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(R.string.activity_month_days),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            count().toString(),
            style = MaterialTheme.typography.titleLarge.tabular.emphasized,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun ActivityDay(
    day: ActivityDayState,
    previous: ActivityDayState?,
    next: ActivityDayState?,
    modifier: Modifier,
    opacity: (Int) -> Float
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    val description = if (day.active) stringResource(R.string.activity_active_date, day.description) else day.description
    val continuation = if (!day.inMonth) animateFloatAsState(if (day.active) 1f else 0f, tween(240)) else null
    val background = if (day.activeIndex != null) {
        val straight = CornerSize(0.dp)
        val band = shape.copy(
            topStart = if (previous != null) straight else shape.topStart,
            bottomStart = if (previous != null) straight else shape.bottomStart,
            topEnd = if (next != null) straight else shape.topEnd,
            bottomEnd = if (next != null) straight else shape.bottomEnd
        )
        Modifier.drawWithCache {
            val outline = band.createOutline(size, layoutDirection, this)
            val center = colors.secondaryContainer.copy(alpha = if (day.inMonth) 1f else 0.36f)
            val edge = colors.secondaryContainer.copy(alpha = 0.68f)
            val start = if (previous != null && previous.inMonth != day.inMonth) edge else center
            val end = if (next != null && next.inMonth != day.inMonth) edge else center
            val stops = listOf(start, center, end)
            val brush = Brush.horizontalGradient(if (layoutDirection == LayoutDirection.Rtl) stops.reversed() else stops)
            onDrawBehind {
                drawOutline(outline, brush, alpha = opacity(day.activeIndex) * (continuation?.value ?: 1f))
            }
        }
    } else Modifier
    Box(
        modifier = modifier
            .then(background)
            .then(if (day.today) Modifier.border(2.dp, colors.primary, shape) else Modifier)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day.day.toString(),
            color = when {
                !day.inMonth -> colors.onSurface.copy(alpha = 0.38f)
                day.active -> colors.onSecondaryContainer
                else -> colors.onSurface
            },
            style = MaterialTheme.typography.bodyMedium.tabular,
            fontWeight = when {
                day.today -> FontWeight.ExtraBold
                day.active -> FontWeight.Medium
                else -> FontWeight.Normal
            }
        )
    }
}
