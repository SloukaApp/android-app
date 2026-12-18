package com.slouka.app.ui.screens.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.practice.PracticeMode
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.ui.onboarding.OnboardingTarget
import com.slouka.app.ui.onboarding.onboardingTarget
import com.slouka.app.ui.screens.practice.model.PracticeViewEvent
import com.slouka.app.ui.screens.practice.model.PracticeViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.theme.selectionLabel
import com.slouka.app.ui.views.buttons.PrimaryButtonLabel
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.cards.wordCardAnchor
import com.slouka.app.ui.views.errors.ErrorPlaceholder

private val PracticeHomeShape = RoundedCornerShape(24.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PracticeHomeCard(
    state: PracticeViewState,
    isLoadingDecks: Boolean,
    deckLoadError: ErrorViewState?,
    onEvent: (PracticeViewEvent) -> Unit,
    onChooseDeck: () -> Unit,
    onRetryDecks: () -> Unit,
    onAnchorChanged: (WordCardAnchor?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val deck = state.deck
    val color = colors.surfaceContainerHigh
    Surface(
        modifier = modifier.onboardingTarget(OnboardingTarget.PRACTICE).onGloballyPositioned { onAnchorChanged(it.wordCardAnchor(color, PracticeHomeShape)) },
        shape = PracticeHomeShape,
        color = color
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_nav_cards_rounded_outline), contentDescription = null, tint = colors.primary)
                Text(stringResource(R.string.practice_title), style = MaterialTheme.typography.titleLarge)
            }

            if (deck == null) {
                when {
                    isLoadingDecks -> CircularProgressIndicator(Modifier.size(24.dp))
                    deckLoadError != null -> {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            ErrorPlaceholder(deckLoadError, enabled, onRetry = onRetryDecks, compact = true)
                        }
                    }
                    else -> Text(stringResource(R.string.practice_no_decks), color = colors.onSurfaceVariant)
                }
            } else {
                OutlinedButton(onClick = onChooseDeck, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                    Text(deck.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Rounded.ExpandMore, contentDescription = stringResource(R.string.decks_choose))
                }
                Text(
                    stringResource(R.string.practice_counts, deck.cardCounts.due, deck.cardCounts.new),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                val modes = PracticeMode.entries
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = state.mode == mode,
                            onClick = { onEvent(PracticeViewEvent.ModeSelected(mode)) },
                            shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                            enabled = enabled,
                            icon = {}
                        ) {
                            val modeLabel = when (mode) {
                                PracticeMode.FORWARD -> R.string.practice_forward
                                PracticeMode.REVERSE -> R.string.practice_reverse
                            }
                            Text(
                                stringResource(modeLabel),
                                style = MaterialTheme.typography.labelLarge.selectionLabel(state.mode == mode),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Button(
                    onClick = { onEvent(PracticeViewEvent.Start) },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val label = if (state.hasActiveSession) R.string.practice_resume else R.string.practice_start
                    PrimaryButtonLabel(stringResource(label))
                }
            }
        }
    }
}

@Preview(name = "Practice on Home", showBackground = true)
@Composable
private fun PracticeHomeCardPreview() {
    SloukaTheme {
        PracticeHomeCard(
            state = PracticeViewState(
                deck = Deck("deck", stringResource(R.string.preview_deck_everyday), DeckVisibility.PRIVATE, DeckCardCounts(24, 3, 8))
            ),
            isLoadingDecks = false,
            deckLoadError = null,
            onEvent = {},
            onChooseDeck = {},
            onRetryDecks = {},
            onAnchorChanged = {}
        )
    }
}
