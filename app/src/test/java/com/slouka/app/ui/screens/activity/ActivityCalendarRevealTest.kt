package com.slouka.app.ui.screens.activity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityCalendarRevealTest {
    @Test
    fun countFollowsTheActiveDaysAndReachesTheExactTotal() {
        val motion = ActivityCalendarReveal(31)
        assertEquals(0, motion.count(0f))
        assertEquals(1f, motion.opacity(0, 0.5f), 0f)
        assertEquals(0f, motion.opacity(30, 0.5f), 0f)
        assertTrue(motion.count(0.5f) in 15..16)
        assertEquals(31, motion.count(1f))
        assertEquals(0, ActivityCalendarReveal(0).count(1f))
    }
}
