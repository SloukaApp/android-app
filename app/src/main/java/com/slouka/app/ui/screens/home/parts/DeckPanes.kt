package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCard
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.screens.deckcards.DeckCardsScreen
import com.slouka.app.ui.screens.deckcards.model.DeckCardsViewState
import com.slouka.app.ui.screens.home.model.DecksViewState
import com.slouka.app.ui.theme.SloukaTheme

@Composable
internal fun DeckPanes(
    decks: @Composable (Modifier) -> Unit,
    cards: @Composable (Modifier, SharedTransitionScope?) -> Unit,
    cardsAction: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    SharedTransitionLayout(modifier.fillMaxSize().centeredWidth(1200.dp)) {
        Row(Modifier.fillMaxSize()) {
            decks(Modifier.weight(0.44f))
            VerticalDivider(Modifier.padding(vertical = 16.dp))
            Box(Modifier.weight(0.56f)) {
                cards(Modifier.fillMaxSize(), this@SharedTransitionLayout)
                Box(Modifier.align(Alignment.BottomEnd).padding(16.dp)) { cardsAction() }
            }
        }
    }
}

@Preview(name = "Landscape", widthDp = 800, heightDp = 340, showBackground = true)
@Preview(name = "Tablet", widthDp = 1100, heightDp = 680, showBackground = true)
@Composable
private fun DeckPanesPreview() {
    SloukaTheme {
        val deck = Deck("1", stringResource(R.string.preview_deck_basics), DeckVisibility.PRIVATE, DeckCardCounts(1, 1, 0))
        val decks = listOf(deck, deck.copy(id = "2", name = stringResource(R.string.preview_deck_travel)))
        val cards = listOf(DeckCard("1", stringResource(R.string.preview_search_apple), isNew = true))
        DeckPanes(
            decks = { modifier ->
                DecksPageView(
                    state = DecksViewState(decks = decks, nextOffset = null),
                    onEvent = {},
                    modifier = modifier,
                    selectedDeckId = deck.id
                )
            },
            cards = { modifier, transition ->
                DeckCardsScreen(
                    state = DeckCardsViewState(deck.id, deck.name, cards, nextOffset = null),
                    event = {},
                    modifier = modifier,
                    paneTransition = transition
                )
            },
            cardsAction = {}
        )
    }
}
