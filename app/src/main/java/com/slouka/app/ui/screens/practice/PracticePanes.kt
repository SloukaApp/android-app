package com.slouka.app.ui.screens.practice

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.screens.practice.model.PracticeRunViewState
import kotlin.math.roundToInt

@Composable
internal fun PracticePanes(
    state: PracticeRunViewState,
    controls: @Composable () -> Unit
) {
    val window = currentAppWindowInfo()
    val split = window.usePracticePanes
    val compact = window.compactHeight

    // Keep the same card composed through a resize, including an in-flight flip.
    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            PracticeCard(state, Modifier.fillMaxSize())
            key(state.cardId) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Box(
                        modifier = Modifier.verticalScroll(rememberScrollState())
                            .padding(if (compact || !split) 16.dp else 20.dp),
                        contentAlignment = Alignment.Center
                    ) { controls() }
                }
            }
        }
    ) { (cardPane, controlPane), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val gap = (if (split && !compact) 24.dp else 16.dp).roundToPx()
        val available = (width - gap).coerceAtLeast(0)
        val groupWidth = available.coerceAtMost(1040.dp.roundToPx())
        val controlsWidth = if (split) {
            (groupWidth * 0.4f).roundToInt().coerceAtLeast(248.dp.roundToPx()).coerceAtMost(groupWidth / 2)
        } else width.coerceAtMost(480.dp.roundToPx())
        // A long error or increased font scale must leave room for the card.
        val controlsHeight = if (split) height else (height - gap).coerceAtLeast(0) * 3 / 5
        val actions = controlPane.measure(Constraints.fixedWidth(controlsWidth).copy(maxHeight = controlsHeight))
        val cardWidth = if (split) groupWidth - actions.width else actions.width
        val space = if (split) height else (height - actions.height - gap).coerceAtLeast(0)
        val cardHeight = space.coerceAtMost((if (split) 440.dp else 420.dp).roundToPx())
        val card = cardPane.measure(Constraints.fixed(cardWidth, cardHeight))
        layout(width, height) {
            if (split) {
                val start = (width - groupWidth - gap) / 2
                card.placeRelative(start, (height - card.height) / 2)
                actions.placeRelative(start + card.width + gap, (height - actions.height) / 2)
            } else {
                card.placeRelative((width - card.width) / 2, (space - card.height) / 2)
                actions.placeRelative((width - actions.width) / 2, height - actions.height)
            }
        }
    }
}
