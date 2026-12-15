package com.slouka.app.practice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PracticeSessionTest {
    private val session = PracticeSession(
        "test", null, PracticeMode.FORWARD, "", null, PracticeFinishReason.COMPLETED, emptyList(), 20, 18
    )

    @Test
    fun successRateUsesAnsweredCards() {
        assertEquals(0.9, session.successRate)
        assertEquals(1.0, session.copy(successful = 20).successRate)
        assertEquals(0.0, session.copy(successful = 0).successRate)
    }

    @Test
    fun emptySessionHasNoPercentage() {
        assertNull(session.copy(answered = 0, successful = 0).successRate)
    }
}
