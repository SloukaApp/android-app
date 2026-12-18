package com.slouka.app.ui.screens.practice

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.practice.PracticeCardContent
import com.slouka.app.practice.PracticeFinishReason
import com.slouka.app.practice.PracticeMode
import com.slouka.app.practice.PracticeSession
import com.slouka.app.practice.PracticeSessionCard
import com.slouka.app.practice.ReviewGrade
import com.slouka.app.ui.hints.FeatureHint
import com.slouka.app.ui.hints.HintAnchor
import com.slouka.app.ui.hints.LocalHints
import com.slouka.app.ui.onboarding.OnboardingTarget
import com.slouka.app.ui.onboarding.onboardingTarget
import com.slouka.app.ui.screens.practice.model.PracticeRunViewState
import com.slouka.app.ui.screens.practice.model.PracticeViewEvent
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.buttons.PrimaryButtonLabel
import com.slouka.app.ui.views.errors.ErrorPlaceholder
import com.slouka.app.ui.views.errors.RetryButton
import com.slouka.app.ui.views.errors.RetryErrorBanner
import com.slouka.app.ui.views.errors.rememberRetrySeconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PracticeScreen(
    state: PracticeRunViewState,
    onEvent: (PracticeViewEvent) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val hints = LocalHints.current
    val total = state.session?.cards?.size ?: 0
    val answered = state.session?.answered ?: 0
    val progress by animateFloatAsState((answered.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f), label = "practice_progress")
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(state.deck.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        IconButton(onClick = { onEvent(PracticeViewEvent.Dismiss) }, enabled = enabled) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
                        }
                    },
                    actions = {
                        if (state.cardNumber > 0) {
                            Text(
                                stringResource(R.string.practice_position, state.cardNumber, total),
                                modifier = Modifier.padding(horizontal = 16.dp),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (state.session?.isFinished == false) {
                            Box {
                                val canFinish = enabled && state.canFinish
                                IconButton(onClick = {
                                    hints?.discover(FeatureHint.FINISH_PRACTICE)
                                    onEvent(PracticeViewEvent.RequestFinish)
                                }, enabled = canFinish) {
                                    Icon(Icons.Rounded.Flag, contentDescription = stringResource(R.string.practice_finish_early))
                                }
                                if (canFinish && state.error == null) HintAnchor(FeatureHint.FINISH_PRACTICE)
                            }
                        }
                    }
                )
                if (total > 0) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                state.isLoading -> CircularProgressIndicator()
                state.card == null -> PracticeStatus(state, onEvent, enabled)
                else -> PracticePanes(state) { PracticeControls(state, onEvent, enabled) }
            }
        }
    }
}

@Composable
private fun PracticeControls(
    state: PracticeRunViewState,
    onEvent: (PracticeViewEvent) -> Unit,
    enabled: Boolean
) {
    val button = Modifier.fillMaxWidth().heightIn(min = 56.dp)
    Column(
        modifier = Modifier.fillMaxWidth().onboardingTarget(OnboardingTarget.RATE),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        val grade = state.grade
        Text(
            text = if (grade == null) stringResource(R.string.practice_rate_prompt)
            else stringResource(R.string.practice_selected_grade, stringResource(grade.label())),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        if (grade == null) {
            ReviewGrade.entries.chunked(2).forEach { grades ->
                Row(button.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    grades.forEach { choice ->
                        FilledTonalButton(
                            onClick = { onEvent(PracticeViewEvent.Rated(choice)) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentPadding = PaddingValues(8.dp),
                            enabled = enabled
                        ) {
                            Text(stringResource(choice.label()), textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        } else {
            FilledTonalButton(
                onClick = { onEvent(PracticeViewEvent.ShowAnswer) },
                enabled = enabled && !state.isAnswerVisible,
                modifier = button.onboardingTarget(OnboardingTarget.ANSWER)
            ) {
                Text(stringResource(R.string.practice_show_answer), textAlign = TextAlign.Center)
            }
            Button(
                onClick = { onEvent(PracticeViewEvent.Next) },
                enabled = enabled && state.canAdvance,
                modifier = button
            ) {
                PrimaryButtonLabel(stringResource(R.string.practice_next))
            }

            when {
                state.isSubmitting -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 4.dp))
                }
                state.card?.pendingGrade != null -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            stringResource(R.string.practice_rate_pending),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        RetryButton(rememberRetrySeconds(state.error), enabled, loading = false) {
                            onEvent(PracticeViewEvent.Retry)
                        }
                    }
                }
                !state.canAdvance && state.error != null -> {
                    RetryErrorBanner(state.error, { onEvent(PracticeViewEvent.Retry) }, enabled = enabled)
                }
            }
        }
    }
}

@Composable
private fun PracticeStatus(state: PracticeRunViewState, onEvent: (PracticeViewEvent) -> Unit, enabled: Boolean) {
    Column(
        modifier = Modifier.widthIn(max = 440.dp).verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val error = state.error
        val session = state.session
        when {
            error != null -> ErrorPlaceholder(error, enabled, onRetry = { onEvent(PracticeViewEvent.Retry) })
            session?.finishReason == PracticeFinishReason.COMPLETED || session?.finishReason == PracticeFinishReason.INTERRUPTED -> {
                PracticeResult(session)
            }
            session != null -> Text(stringResource(R.string.practice_missing_cards), textAlign = TextAlign.Center)
            else -> Text(stringResource(R.string.practice_empty), textAlign = TextAlign.Center)
        }
        TextButton(onClick = { onEvent(PracticeViewEvent.Dismiss) }, enabled = enabled) {
            Text(stringResource(R.string.practice_back_home))
        }
    }
}

private fun ReviewGrade.label() = when (this) {
    ReviewGrade.AGAIN -> R.string.practice_grade_again
    ReviewGrade.HARD -> R.string.practice_grade_hard
    ReviewGrade.GOOD -> R.string.practice_grade_good
    ReviewGrade.EASY -> R.string.practice_grade_easy
}

@Preview(name = "Practice session", showBackground = true)
@Preview(name = "Landscape", widthDp = 945, heightDp = 436, locale = "be", showBackground = true)
@Preview(name = "Tablet", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun PracticeScreenPreview() {
    val deck = Deck("deck", stringResource(R.string.preview_deck_everyday), DeckVisibility.PRIVATE, DeckCardCounts(24, 3, 8))
    val card = PracticeSessionCard(
        "card", "word", "word", 0, null, PracticeCardContent("лён", listOf(stringResource(R.string.preview_practice_flax)))
    )
    SloukaTheme {
        PracticeScreen(
            state = PracticeRunViewState(
                deck = deck,
                mode = PracticeMode.FORWARD,
                session = PracticeSession("session", deck.id, PracticeMode.FORWARD, "", null, null, listOf(card), 0, 0),
                cardId = card.id,
                isLoading = false
            ),
            onEvent = {}
        )
    }
}
