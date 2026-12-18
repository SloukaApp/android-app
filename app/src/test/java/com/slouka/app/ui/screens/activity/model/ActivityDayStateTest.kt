package com.slouka.app.ui.screens.activity.model

import com.slouka.app.stats.ActivityCalendar
import com.slouka.app.stats.ActivityMonth
import java.util.Calendar
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityDayStateTest {
    @Test
    fun overviewKeepsSeparatePracticeDaysAcrossNewYear() {
        val calendar = ActivityCalendar(
            "2027-01-01", "Europe/Minsk", setOf("2026-12-29", "2027-01-01", "2027-01-02")
        )
        val start = ActivityDayState.weekStart(calendar.today, Locale.UK)
        val week = ActivityDayState.week(start, calendar, Locale.UK)
        assertEquals(listOf(28, 29, 30, 31, 1, 2, 3), week.map { it.day })
        assertEquals(listOf(29, 1), week.filter { it.active }.map { it.day })
        assertEquals(1, week.single { it.today }.day)
        assertTrue(week.all { it.inMonth })
    }

    @Test
    fun overviewStartsOnLocalFirstDayAndIncludesLeapDay() {
        val calendar = ActivityCalendar("2024-03-01", "UTC", setOf("2024-02-29"))
        val start = ActivityDayState.weekStart(calendar.today, Locale.US)
        val week = ActivityDayState.week(start, calendar, Locale.US)
        assertEquals(listOf(25, 26, 27, 28, 29, 1, 2), week.map { it.day })
        assertEquals(29, week.single { it.active }.day)
        assertFalse(week.single { it.today }.active)
    }

    @Test
    fun decemberExtendsBothStreaksWithoutCountingNeighborsTwice() {
        val calendar = ActivityCalendar(
            today = "2027-01-01",
            timezone = "Europe/Minsk",
            activeDates = setOf("2026-11-30", "2026-12-01", "2026-12-31", "2027-01-01")
        )
        val weeks = ActivityDayState.weeks(ActivityMonth(2026, 12), calendar, Locale.UK, Calendar.MONDAY)
        assertEquals(6, weeks.size)
        assertTrue(weeks.all { it.size == 7 })
        val days = weeks.flatten()
        assertEquals(30, days.first().day)
        assertFalse(days.first().inMonth)
        assertEquals(10, days.last().day)
        assertFalse(days.last().inMonth)
        assertEquals(listOf(30, 1, 31, 1), days.filter { it.active }.map { it.day })
        assertEquals(listOf(0, 0, 1, 1), days.mapNotNull { it.activeIndex })
        assertFalse(days.any { it.today })
        assertTrue(days[32].description.contains("2027"))
    }

    @Test
    fun aBreakOnEitherSideStopsTheContinuation() {
        val calendar = ActivityCalendar(
            today = "2027-01-10",
            timezone = "Europe/Minsk",
            activeDates = setOf("2026-11-29", "2026-12-01", "2026-12-31", "2027-01-01", "2027-01-02", "2027-01-04")
        )
        val days = ActivityDayState.weeks(ActivityMonth(2026, 12), calendar, Locale.US, Calendar.SUNDAY).flatten()
        assertEquals(listOf(1, 31, 1, 2), days.filter { it.active }.map { it.day })
        assertEquals(listOf(0, 1, 1, 1), days.mapNotNull { it.activeIndex })
    }

    @Test
    fun leapDayIsMarkedOnlyInItsOwnMonth() {
        val calendar = ActivityCalendar("2024-02-29", "UTC", setOf("2024-02-29"))
        val february = ActivityDayState.weeks(ActivityMonth(2024, 2), calendar, Locale.US, Calendar.SUNDAY).flatten()
        assertEquals(29, february.count { it.inMonth })
        assertTrue(february[32].active && february[32].today)
        assertEquals(1, february[33].day)
        assertFalse(february[33].inMonth)
        val march = ActivityDayState.weeks(ActivityMonth(2024, 3), calendar, Locale.US, Calendar.SUNDAY).flatten()
        assertFalse(march.any { it.today || it.active })
    }

    @Test
    fun shortAndLongMonthsHaveTheSamePageHeight() {
        val short = ActivityDayState.weeks(ActivityMonth(2021, 2), null, Locale.UK, Calendar.MONDAY)
        val long = ActivityDayState.weeks(ActivityMonth(2021, 8), null, Locale.UK, Calendar.MONDAY)
        assertEquals(short.size, long.size)
        assertEquals(1, short.first().first().day)
        assertEquals(31, long.flatten().count { it.inMonth })
        assertTrue(long.last().first().inMonth)
        assertFalse(short.last().first().inMonth)
    }
}
