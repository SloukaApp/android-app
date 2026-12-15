package com.slouka.app.ui.screens.home.parts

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
import com.slouka.app.ui.clickLabel
import com.slouka.app.ui.screens.home.model.DeckEditorViewState
import com.slouka.app.ui.screens.home.model.DecksViewEvent
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.waitForLabel
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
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

            this.instrumentation.waitForLabel(R.string.decks_visibility_by_link_description)
            this.instrumentation.clickLabel(R.string.decks_visibility_private)
            this.instrumentation.waitForLabel(R.string.decks_visibility_private_description)
            this.instrumentation.clickLabel(R.string.decks_save)
            this.instrumentation.waitForIdleSync()
            assertEquals(DeckLinkVisibility.PRIVATE, savedVisibility.get())
        }
    }
}
