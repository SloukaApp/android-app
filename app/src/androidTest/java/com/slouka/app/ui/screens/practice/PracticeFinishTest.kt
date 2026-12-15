package com.slouka.app.ui.screens.practice

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.practice.PracticeCardContent
import com.slouka.app.practice.PracticeFinishReason
import com.slouka.app.practice.PracticeMode
import com.slouka.app.practice.PracticeSession
import com.slouka.app.practice.PracticeSessionCard
import com.slouka.app.ui.clickLabel
import com.slouka.app.ui.screens.practice.model.PracticeFinishViewState
import com.slouka.app.ui.screens.practice.model.PracticeRunViewState
import com.slouka.app.ui.screens.practice.model.PracticeViewEvent
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.waitForLabel
import com.slouka.app.ui.waitForText
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PracticeFinishTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun cancelKeepsTheCardAndFinishingWithoutAnswersShowsNoScore() {
        val deck = Deck("deck", "Words", DeckVisibility.PRIVATE, DeckCardCounts(1, 1, 0))
        val card = PracticeSessionCard("one", "apple", "apple", 0, null, PracticeCardContent("яблык", listOf("Плод яблыні.")))
        val session = PracticeSession("session", deck.id, PracticeMode.FORWARD, "", null, null, listOf(card), 0, 0)
        val run = PracticeRunViewState(deck, session.mode, session, card.id, isLoading = false)
        val state = mutableStateOf(run)
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    SloukaTheme {
                        PracticeDialog(state.value, anchor = null) { event ->
                            state.value = when (event) {
                                PracticeViewEvent.RequestFinish -> run.copy(finishConfirmation = PracticeFinishViewState())
                                PracticeViewEvent.DismissFinish -> run
                                PracticeViewEvent.ConfirmFinish -> run.copy(
                                    session = session.copy(finishReason = PracticeFinishReason.INTERRUPTED), cardId = null
                                )
                                else -> error("Unexpected event: $event")
                            }
                        }
                    }
                }
            }
            this.instrumentation.clickLabel(R.string.practice_finish_early)
            this.instrumentation.waitForLabel(R.string.practice_finish_title)
            this.instrumentation.clickLabel(R.string.common_cancel)
            this.instrumentation.waitForText("яблык")
            this.instrumentation.clickLabel(R.string.practice_finish_early)
            this.instrumentation.clickLabel(R.string.practice_finish)
            this.instrumentation.waitForLabel(R.string.practice_interrupted)
            this.instrumentation.waitForText(this.instrumentation.targetContext.getString(R.string.practice_reviewed, 0, 1))
        }
    }
}
