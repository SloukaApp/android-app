package com.slouka.app.ui.screens.home.parts

import android.accessibilityservice.AccessibilityServiceInfo
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckLinkVisibility
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.ui.screens.home.model.DeckEditorViewState
import com.slouka.app.ui.screens.home.model.DecksViewEvent
import com.slouka.app.ui.theme.SloukaTheme
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeckEditorVisibilityTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun selectionStartsAtCurrentVisibilityAndIsIncludedWhenSaving() {
        val deck = Deck("deck", "Everyday words", DeckVisibility.BY_LINK, DeckCardCounts(2, 2, 0))
        val draft = mutableStateOf(DeckEditorViewState(original = deck))
        val savedVisibility = AtomicReference<DeckLinkVisibility?>()

        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    SloukaTheme {
                        DeckEditorForm(draft.value, enabled = true, onEvent = { event ->
                            when (event) {
                                is DecksViewEvent.VisibilityChanged ->
                                    draft.value = draft.value.copy(visibility = event.visibility.deckVisibility)
                                DecksViewEvent.Save -> savedVisibility.set(draft.value.visibilityChange)
                                else -> Unit
                            }
                        })
                    }
                }
            }

            this.waitForLabel(R.string.decks_visibility_by_link_description)
            assertTrue(this.waitForLabel(R.string.decks_visibility_private, clickable = true)
                .performAction(AccessibilityNodeInfo.ACTION_CLICK))
            this.waitForLabel(R.string.decks_visibility_private_description)
            assertTrue(this.waitForLabel(R.string.decks_save, clickable = true).performAction(AccessibilityNodeInfo.ACTION_CLICK))
            this.instrumentation.waitForIdleSync()
            assertEquals(DeckLinkVisibility.PRIVATE, savedVisibility.get())
        }
    }

    private fun waitForLabel(label: Int, clickable: Boolean = false): AccessibilityNodeInfo {
        val text = this.instrumentation.targetContext.getString(label)
        val automation = this.instrumentation.uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        }
        val deadline = SystemClock.uptimeMillis() + 5_000L
        var visibleLabels: List<String>
        do {
            val nodes = automation.windows.asSequence().mapNotNull { it.root }.flatMap { it.descendants() }
                .filter { it.packageName == this.instrumentation.targetContext.packageName }.toList()
            val labels = nodes.asSequence().filter { it.text?.toString() == text }
            val node = if (clickable) labels.flatMap { generateSequence(it) { parent -> parent.parent } }
                .firstOrNull { it.isClickable && it.isEnabled }
            else labels.firstOrNull()
            if (node != null) return node
            visibleLabels = nodes.mapNotNull { it.text?.toString() }
            SystemClock.sleep(50)
        } while (SystemClock.uptimeMillis() < deadline)
        error("Could not find $text. Visible nodes $visibleLabels")
    }

    private fun AccessibilityNodeInfo.descendants(): Sequence<AccessibilityNodeInfo> = sequence {
        yield(this@descendants)
        for (index in 0 until this@descendants.childCount) {
            this@descendants.getChild(index)?.let { yieldAll(it.descendants()) }
        }
    }
}
