package com.slouka.app.ui.screens.sessions.model

import com.slouka.app.account.session.AccountSession
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionsViewStateTest {
    private val current = AccountSession("current", Instant.fromEpochMilliseconds(0), isCurrent = true)
    private val other = this.current.copy(id = "other", isCurrent = false)
    private val state = SessionsViewState(sessions = listOf(this.current, this.other), isLoading = false)

    @Test
    fun tappingAnotherSessionMovesTheExpandedSection() {
        val first = this.state.toggleDetails(this.current.id)
        assertEquals(this.current.id, first.expandedId)
        val second = first.toggleDetails(this.other.id)
        assertEquals(this.other.id, second.expandedId)
        assertNull(second.toggleDetails(this.other.id).expandedId)
    }

    @Test
    fun removingASessionOnlyClosesItsOwnDetails() {
        val expanded = this.state.toggleDetails(this.other.id)
        val removed = expanded.withoutSession(this.other.id)
        assertNull(removed.expandedId)
        assertEquals(listOf(this.current), removed.sessions)
        assertEquals(removed, removed.toggleDetails(this.other.id))
        assertEquals(this.current.id, this.state.toggleDetails(this.current.id).withoutSession(this.other.id).expandedId)
    }
}
