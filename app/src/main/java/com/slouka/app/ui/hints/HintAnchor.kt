package com.slouka.app.ui.hints

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.R
import com.slouka.app.ui.onboarding.LocalOnboarding
import com.slouka.app.ui.views.decos.AnimatedGestureIcon
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

internal val LocalHints = compositionLocalOf<HintsViewModel?> { null }

@Composable
private fun HintEffect(hint: FeatureHint, hints: HintsViewModel, ready: Boolean, show: suspend () -> Unit) {
    LaunchedEffect(ready, hint, hints) {
        if (!ready) return@LaunchedEffect
        // Wait for the page transition and give direct interaction priority.
        delay(if (hint == FeatureHint.CARD_MENU || hint == FeatureHint.SEARCH_SWIPE) 1050L else 800L)
        if (!hints.show(hint)) return@LaunchedEffect
        try {
            show()
        } finally {
            hints.dismiss(hint)
        }
    }
}

@Composable
internal fun InlineHint(hint: FeatureHint, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val hints = LocalHints.current ?: return
    val tour = LocalOnboarding.current ?: return
    val state by hints.state.collectAsStateWithLifecycle()
    val active = state.active == hint
    if (state.enabled && tour.step == null && (active || hint.name !in state.seen)) {
        HintEffect(hint, hints, active || (enabled && LocalWindowInfo.current.isWindowFocused)) { awaitCancellation() }
    }

    AnimatedVisibility(visible = active) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHighest
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (hint) {
                    FeatureHint.CALENDAR_SWIPE, FeatureHint.SEARCH_SWIPE, FeatureHint.SESSION_SWIPE ->
                        AnimatedGestureIcon(tour.pointer, tour.animated.value, swipe = true)
                    FeatureHint.DECK_MENU, FeatureHint.CARD_MENU ->
                        AnimatedGestureIcon(tour.pointer, tour.animated.value, hold = true)
                    else -> Unit
                }
                Text(
                    stringResource(hint.text),
                    modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall
                )
                TextButton(onClick = { hints.dismiss(hint) }) { Text(stringResource(R.string.hint_got_it)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BoxScope.HintAnchor(hint: FeatureHint) {
    val hints = LocalHints.current ?: return
    val tour = LocalOnboarding.current ?: return
    val state by hints.state.collectAsStateWithLifecycle()
    val tooltip = rememberTooltipState(isPersistent = true)
    if (!state.enabled || tour.step != null) return
    if (hint.name in state.seen && state.active != hint && !tooltip.isVisible) return

    val window = LocalWindowInfo.current
    var visible by remember { mutableStateOf(false) }
    val ready = visible && window.isWindowFocused
    HintEffect(hint, hints, ready) { tooltip.show() }
    LaunchedEffect(state.active) {
        if (state.active != hint && tooltip.isVisible) tooltip.dismiss()
    }

    Box(Modifier.matchParentSize().onGloballyPositioned {
        val bounds = it.boundsInWindow()
        visible = !bounds.isEmpty && bounds.height >= it.size.height * 0.8f &&
            bounds.width >= it.size.width * 0.8f
    }) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
            state = tooltip,
            enableUserInput = false,
            focusable = false,
            hasAction = true,
            tooltip = {
                RichTooltip(
                    caretShape = TooltipDefaults.caretShape(),
                    action = {
                        TextButton(onClick = tooltip::dismiss) { Text(stringResource(R.string.hint_got_it)) }
                    }
                ) {
                    Text(stringResource(hint.text))
                }
            }
        ) { Spacer(Modifier.fillMaxSize()) }
    }
}
