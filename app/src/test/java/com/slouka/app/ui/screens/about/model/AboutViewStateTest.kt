package com.slouka.app.ui.screens.about.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutViewStateTest {
    @Test
    fun seventhTapRevealsDiagnosticsOnce() {
        var state = AboutViewState()
        repeat(6) {
            state = state.tap()
            assertFalse(state.diagnosticsOpen)
            assertEquals(it + 1, state.taps)
        }
        val open = state.tap()
        assertTrue(open.diagnosticsOpen)
        assertEquals(0, open.taps)
        assertEquals(open, open.tap())
    }
}
