package com.slouka.app.ui.screens.practice

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.practice.PracticeCardContent
import com.slouka.app.practice.PracticeMode
import com.slouka.app.ui.screens.practice.model.PracticeRunViewState
import com.slouka.app.ui.theme.headword
import com.slouka.app.ui.views.cards.WordCardShape
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun PracticeCard(state: PracticeRunViewState, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { WordCardShape() }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) -1 else 1
    val hasNextCard = state.session?.cards.orEmpty().any {
        it.id != state.cardId && it.cardId != null && it.content != null && it.grade == null
    }

    Box(modifier, contentAlignment = Alignment.Center) {
        Box(Modifier.widthIn(max = 480.dp).fillMaxSize()) {
            if (hasNextCard) {
                Surface(
                    Modifier.fillMaxSize().padding(start = 10.dp, end = 10.dp, top = 13.dp),
                    shape = shape,
                    color = colors.surfaceContainerHigh
                ) {}
            }

            AnimatedContent(
                targetState = state,
                modifier = Modifier.fillMaxSize().padding(bottom = 10.dp),
                transitionSpec = {
                    (slideInVertically(tween(360, easing = FastOutSlowInEasing)) { it / 13 } + fadeIn(tween(260)))
                        .togetherWith(slideOutHorizontally(tween(340, easing = FastOutSlowInEasing)) { direction * it } + fadeOut(tween(300)))
                        .apply { targetContentZIndex = -1f }
                },
                contentKey = { it.cardId },
                label = "practice_card"
            ) { shown ->
                val content = shown.card?.content
                if (content != null) {
                    TurningPracticeCard(content, shown.mode, shown.isAnswerVisible, direction)
                }
            }
        }
    }
}

@Composable
private fun TurningPracticeCard(content: PracticeCardContent, mode: PracticeMode, revealed: Boolean, direction: Int) {
    val turn by animateFloatAsState(
        targetValue = if (revealed) 180f else 0f,
        animationSpec = tween(480, easing = FastOutSlowInEasing),
        label = "practice_card_turn"
    )
    val back = turn >= 90f
    val showWord = (mode == PracticeMode.FORWARD) != back
    val colors = MaterialTheme.colorScheme
    val shape = remember { WordCardShape() }

    Surface(
        modifier = Modifier.fillMaxSize().graphicsLayer {
            rotationY = direction * if (back) turn - 180f else turn
            translationY = -8.dp.toPx() * sin(turn * PI / 180).toFloat()
            cameraDistance = 24f * density
        },
        shape = shape,
        color = if (back) colors.secondaryContainer else colors.surfaceContainerHighest,
        contentColor = if (back) colors.onSecondaryContainer else colors.onSurface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(if (back) R.string.practice_answer else R.string.practice_prompt),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium
            )
            key(back) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showWord) {
                            Text(
                                content.word,
                                style = MaterialTheme.typography.headlineMedium.headword,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            val definitions = content.definitions.filter { it.isNotBlank() }
                            if (definitions.isEmpty()) {
                                Text(stringResource(R.string.practice_no_meaning), textAlign = TextAlign.Center)
                            } else {
                                definitions.forEachIndexed { index, definition ->
                                    val text = if (definitions.size == 1) definition
                                    else stringResource(R.string.practice_numbered_meaning, index + 1, definition)
                                    Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
