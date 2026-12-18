package com.slouka.app.ui.screens.shareddeck

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.slouka.app.R
import com.slouka.app.decks.DeckCard
import com.slouka.app.decks.DeckCardDetails
import com.slouka.app.decks.SharedDeck
import com.slouka.app.decks.SharedDeckCard
import com.slouka.app.ui.screens.deckcards.DeckCardsScreen
import com.slouka.app.ui.screens.deckcards.model.DeckCardDetailsViewState
import com.slouka.app.ui.screens.deckcards.model.DeckCardsViewState
import com.slouka.app.ui.screens.shareddeck.model.SharedDeckCardDetailsViewState
import com.slouka.app.ui.screens.shareddeck.model.SharedDeckViewEvent
import com.slouka.app.ui.screens.shareddeck.model.SharedDeckViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.words.WordMeaning
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedDeckCardTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val meaning = WordMeaning("Плод яблыні")

    @Test
    fun sharedCardOpensWithoutEditingAndReturnsToList() {
        val card = SharedDeckCard("one", "яблык")
        val state = mutableStateOf(SharedDeckViewState(
            deck = SharedDeck("deck", "Садавіна"), cards = listOf(card), nextOffset = null
        ))
        val events = mutableListOf<SharedDeckViewEvent>()
        this.compose.setContent {
            SloukaTheme {
                SharedDeckScreen(
                    state = state.value,
                    onEvent = { event ->
                        events.add(event)
                        val opened = when (event) {
                            is SharedDeckViewEvent.CardOpened -> SharedDeckCardDetailsViewState(card, listOf(meaning))
                            SharedDeckViewEvent.DismissCardDetails -> state.value.openedCard?.copy(isClosing = true)
                            SharedDeckViewEvent.CardDetailsClosed -> null
                            else -> error("Unexpected event: $event")
                        }
                        state.value = state.value.copy(openedCard = opened)
                    },
                    onBack = {},
                    onMyDecks = {},
                    onCopyAssembled = { _, _ -> }
                )
            }
        }
        this.compose.onNodeWithText(card.word)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnLongClick))
            .performClick()
        this.compose.onNodeWithText(this.meaning.definition).assertIsDisplayed()
        this.compose.onNodeWithText(this.context.getString(R.string.deck_progress_title)).assertDoesNotExist()
        this.compose.onNodeWithContentDescription(this.context.getString(R.string.word_card_editor_edit)).assertDoesNotExist()
        this.compose.onNodeWithContentDescription(this.context.getString(R.string.deck_card_details_close)).performClick()
        this.compose.onNodeWithText(this.meaning.definition).assertDoesNotExist()
        this.compose.onNodeWithText(card.word).assertIsDisplayed()
        assertEquals(listOf(
            SharedDeckViewEvent.CardOpened(card.id),
            SharedDeckViewEvent.DismissCardDetails,
            SharedDeckViewEvent.CardDetailsClosed
        ), events)
    }

    @Test
    fun ownCardKeepsItsNoteAndEditAction() {
        val card = DeckCard("one", "яблык", isNew = true)
        val details = DeckCardDetails(card, listOf(this.meaning), "Антонаўка")
        val state = DeckCardsViewState(
            deckId = "deck", cards = listOf(card), nextOffset = null,
            openedCard = DeckCardDetailsViewState(card, details)
        )
        var edited: DeckCardDetails? = null
        this.compose.setContent {
            SloukaTheme {
                DeckCardsScreen(state, event = {}, onEditCard = { selected, _, _ -> edited = selected })
            }
        }
        this.compose.onNodeWithText("Антонаўка").assertIsDisplayed()
        this.compose.onNodeWithText(this.context.getString(R.string.deck_progress_title)).assertIsDisplayed()
        this.compose.onNodeWithText(this.context.getString(R.string.deck_progress_new)).assertDoesNotExist()
        this.compose.onNodeWithContentDescription(this.context.getString(R.string.word_card_editor_edit)).performClick()
        this.compose.runOnIdle { assertEquals(details, edited) }
    }
}
