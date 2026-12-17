package com.slouka.app.notifications

import com.slouka.app.decks.DeckCardCounts

internal data class PracticeReminder(val streak: Int, val due: Int) {
    companion object {
        fun create(days: Int, reviewed: Boolean, counts: List<DeckCardCounts>?): PracticeReminder? {
            if (reviewed || counts != null && counts.none { it.due > 0 || it.new > 0 }) return null
            return PracticeReminder(days, counts?.sumOf { it.due } ?: 0)
        }
    }
}
