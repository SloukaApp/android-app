package com.slouka.app.ui.screens.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.stats.ActivityCalendar
import com.slouka.app.stats.ActivityMonth
import com.slouka.app.ui.screens.activity.model.ActivityDayState
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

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
        Text(title, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, stringResource(R.string.activity_next_month))
        }
    }
}

@Composable
internal fun ActivityCalendarView(month: ActivityMonth, calendar: ActivityCalendar?, locale: Locale) {
    val firstWeekday = remember(locale) { Calendar.getInstance(locale).firstDayOfWeek }
    val weekdays = remember(locale, firstWeekday) {
        val names = DateFormatSymbols(locale).shortWeekdays
        List(7) { names[(firstWeekday - 1 + it) % 7 + 1] }
    }
    val weeks = remember(month, calendar, locale, firstWeekday) {
        ActivityDayState.weeks(month, calendar, locale, firstWeekday)
    }
    Column {
        Row(Modifier.fillMaxWidth()) {
            weekdays.forEach { day ->
                Text(
                    day, Modifier.weight(1f).padding(vertical = 10.dp), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Column(Modifier.calendarGrid(weeks.size, MaterialTheme.colorScheme.outlineVariant)) {
            weeks.forEach { week ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    week.forEachIndexed { column, day ->
                        ActivityDay(
                            day = day,
                            previousActive = week.getOrNull(column - 1)?.active == true,
                            nextActive = week.getOrNull(column + 1)?.active == true,
                            modifier = Modifier.weight(1f).height(34.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.calendarGrid(weeks: Int, lineColor: Color): Modifier = drawBehind {
    val width = 1.dp.toPx()
    for (row in 0..weeks) {
        val y = size.height * row / weeks
        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), width, alpha = 0.65f)
    }
    for (column in 1..6) {
        val x = size.width * column / 7
        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), width, alpha = 0.45f)
    }
}

@Composable
private fun ActivityDay(day: ActivityDayState, previousActive: Boolean, nextActive: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    val description = if (day.active) stringResource(R.string.activity_active_date, day.description) else day.description
    val background = if (day.active) {
        val straight = CornerSize(0.dp)
        Modifier.background(
            colors.secondaryContainer,
            shape.copy(
                topStart = if (previousActive) straight else shape.topStart,
                bottomStart = if (previousActive) straight else shape.bottomStart,
                topEnd = if (nextActive) straight else shape.topEnd,
                bottomEnd = if (nextActive) straight else shape.bottomEnd
            )
        )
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
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (day.today) FontWeight.Bold else null
        )
    }
}
