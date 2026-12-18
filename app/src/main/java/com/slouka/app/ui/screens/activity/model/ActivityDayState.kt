package com.slouka.app.ui.screens.activity.model

import com.slouka.app.stats.ActivityCalendar
import com.slouka.app.stats.ActivityMonth
import java.text.DateFormat
import java.util.Calendar
import java.util.Locale

internal data class ActivityDayState(
    val day: Int,
    val description: String,
    val inMonth: Boolean,
    val today: Boolean,
    val activeIndex: Int?
) {
    val active: Boolean get() = this.activeIndex != null

    companion object {
        fun weekStart(today: String, locale: Locale): Calendar {
            val cursor = ActivityMonth.fromDate(today).calendar()
            cursor.set(Calendar.DAY_OF_MONTH, today.takeLast(2).toInt())
            val first = Calendar.getInstance(locale).firstDayOfWeek
            cursor.add(Calendar.DAY_OF_MONTH, -((cursor.get(Calendar.DAY_OF_WEEK) - first + 7) % 7))
            return cursor
        }

        fun week(start: Calendar, calendar: ActivityCalendar, locale: Locale): List<ActivityDayState> {
            val cursor = start.clone() as Calendar
            val format = DateFormat.getDateInstance(DateFormat.FULL, locale).apply { timeZone = cursor.timeZone }
            var count = 0
            return List(7) {
                val day = cursor.get(Calendar.DAY_OF_MONTH)
                val month = ActivityMonth(cursor.get(Calendar.YEAR), cursor.get(Calendar.MONTH) + 1)
                val date = month.dateOf(day)
                val active = date <= calendar.today && date in calendar.activeDates
                val cell = ActivityDayState(day, format.format(cursor.time), true, date == calendar.today, if (active) count++ else null)
                cursor.add(Calendar.DAY_OF_MONTH, 1)
                cell
            }
        }

        fun weeks(month: ActivityMonth, calendar: ActivityCalendar?, locale: Locale, firstWeekday: Int): List<List<ActivityDayState>> {
            val cursor = month.calendar()
            val offset = (cursor.get(Calendar.DAY_OF_WEEK) - firstWeekday + 7) % 7
            val last = offset + cursor.getActualMaximum(Calendar.DAY_OF_MONTH) - 1
            val format = DateFormat.getDateInstance(DateFormat.FULL, locale).apply { timeZone = cursor.timeZone }
            cursor.add(Calendar.DAY_OF_MONTH, -offset)
            var count = 0
            val days = MutableList(42) { index ->
                val day = cursor.get(Calendar.DAY_OF_MONTH)
                val inMonth = index in offset..last
                val date = when {
                    index < offset -> month.shift(-1)
                    index > last -> month.shift(1)
                    else -> month
                }?.dateOf(day)
                val active = date != null && calendar != null && date <= calendar.today && date in calendar.activeDates
                val cell = ActivityDayState(
                    day = day,
                    description = format.format(cursor.time),
                    inMonth = inMonth,
                    today = inMonth && date == calendar?.today,
                    activeIndex = when {
                        !active -> null
                        inMonth -> count++
                        index < offset -> 0
                        else -> count - 1
                    }
                )
                cursor.add(Calendar.DAY_OF_MONTH, 1)
                cell
            }

            // Outside the month, keep only unbroken continuations of its first and last days.
            for (index in offset - 1 downTo 0) {
                if (!days[index + 1].active) days[index] = days[index].copy(activeIndex = null)
            }
            for (index in last + 1..days.lastIndex) {
                if (!days[index - 1].active) days[index] = days[index].copy(activeIndex = null)
            }
            return days.chunked(7)
        }
    }
}
