package com.slouka.app.notifications

import com.slouka.app.decks.DeckCardCounts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PracticeReminderTest {
    private val counts = listOf(DeckCardCounts(10, 2, 3), DeckCardCounts(5, 0, 1))

    @Test
    fun reviewOrEmptyScheduleSuppressesBothKindsOfReminders() {
        assertNull(PracticeReminder.create(3, true, this.counts))
        assertNull(PracticeReminder.create(0, true, null))
        assertNull(PracticeReminder.create(0, false, emptyList()))
        assertNull(PracticeReminder.create(12, false, listOf(DeckCardCounts(10, 0, 0))))
    }

    @Test
    fun onlyDueCardsContributeToTheCount() {
        assertEquals(PracticeReminder(0, 4), PracticeReminder.create(0, false, this.counts))
        assertEquals(PracticeReminder(3, 4), PracticeReminder.create(3, false, this.counts))
        assertEquals(PracticeReminder(0, 0), PracticeReminder.create(0, false, null))
        assertEquals(PracticeReminder(0, 0), PracticeReminder.create(0, false, listOf(DeckCardCounts(1, 1, 0))))
    }
}
