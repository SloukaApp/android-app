package com.slouka.app.stats

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityMonthTest {
    @Test
    fun monthNavigationWrapsAndKeepsChronologicalOrder() {
        val december = ActivityMonth.fromDate("2026-12-31")
        val january = ActivityMonth.fromDate("2027-01-01")
        assertEquals(january, december.shift(1))
        assertEquals(december, january.shift(-1))
        assertTrue(january > december)
    }

    @Test
    fun calendarUsesGregorianWeekdaysAndLeapDays() {
        val month = ActivityMonth(2024, 2)
        val calendar = month.calendar()
        assertEquals(Calendar.THURSDAY, calendar.get(Calendar.DAY_OF_WEEK))
        assertEquals(29, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
        assertEquals("2024-02-29", month.dateOf(29))
    }

    @Test
    fun monthNavigationStaysWithinApiBounds() {
        assertNull(ActivityMonth(1, 1).shift(-1))
        assertNull(ActivityMonth(9999, 12).shift(1))
    }
}
