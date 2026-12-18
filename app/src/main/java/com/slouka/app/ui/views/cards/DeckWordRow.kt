package com.slouka.app.ui.views.cards

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.hints.FeatureHint
import com.slouka.app.ui.hints.HintAnchor
import com.slouka.app.ui.screens.home.parts.DeckStackMotion
import com.slouka.app.ui.screens.home.parts.centerOnScreen
import com.slouka.app.ui.screens.home.parts.deckRowFlight
import com.slouka.app.ui.screens.home.parts.deckRowTextMotion
import com.slouka.app.ui.theme.headword
import com.slouka.app.ui.views.settings.GroupedListDefaults

@Composable
internal fun DeckWordRow(
    cardId: String,
    word: String,
    shape: RoundedCornerShape,
    index: Int,
    opening: DeckStackMotion?,
    covered: Boolean,
    onCoveredPositioned: (DeckWordAnchor) -> Unit,
    onOpen: ((DeckWordAnchor) -> Unit)?,
    modifier: Modifier = Modifier,
    paneTransition: SharedTransitionScope? = null,
    isNew: Boolean = false,
    loadingEditor: Boolean = false,
    onMenuOpen: ((String, WordCardAnchor) -> Unit)? = null,
    showMenuHint: Boolean = false,
    menu: (@Composable () -> Unit)? = null
) {
    var center by remember { mutableStateOf(Offset.Unspecified) }
    var rowCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val container = GroupedListDefaults.containerColor()
    val layoutDirection = LocalLayoutDirection.current
    val measureRow = Modifier.onGloballyPositioned { coordinates ->
        rowCoordinates = coordinates
        center = coordinates.centerOnScreen()
    }
    val click = if (onOpen == null) Modifier else Modifier.combinedClickable(
        onClickLabel = stringResource(R.string.deck_card_details_open),
        onLongClickLabel = if (onMenuOpen != null) stringResource(R.string.deck_card_open_menu) else null,
        onLongClick = if (onMenuOpen != null) {
            { rowCoordinates?.wordCardAnchor(container, shape)?.let { onMenuOpen(cardId, it) } }
        } else null,
        onClick = { rowCoordinates?.deckWordAnchor(cardId, shape)?.let(onOpen) }
    )
    // Render travelling rows above both panes until they reach their list positions.
    val overlay = if (paneTransition != null && opening != null) {
        with(paneTransition) {
            Modifier.renderInSharedTransitionScopeOverlay(renderInOverlay = { opening.rowProgress(index) < 1f })
        }
    } else Modifier
    val flight = Modifier.deckRowFlight(opening, index, layoutDirection) { center }
    val textMotion = Modifier.deckRowTextMotion(opening, index)
    val visibility = if (covered) {
        Modifier.onGloballyPositioned { it.deckWordAnchor(cardId, shape)?.let(onCoveredPositioned) }
            .drawWithContent {}
    } else Modifier
    Box(modifier.then(overlay).then(measureRow).then(visibility)) {
        Surface(modifier = flight.then(click), shape = shape, color = container) {
            DeckWordRowContent(word, isNew, textMotion, loadingEditor)
        }
        if (showMenuHint) HintAnchor(FeatureHint.CARD_MENU)
        if (menu != null) Box(Modifier.align(Alignment.CenterEnd)) { menu() }
    }
}

private fun LayoutCoordinates.deckWordAnchor(cardId: String, shape: RoundedCornerShape): DeckWordAnchor? {
    if (!this.isAttached) return null
    val origin = this.localToScreen(Offset.Zero)
    if (!origin.isSpecified) return null
    val bounds = Rect(origin, Size(this.size.width.toFloat(), this.size.height.toFloat()))
    return DeckWordAnchor(cardId, bounds, shape)
}

@Composable
internal fun KeepDeckWordVisible(list: LazyListState, index: Int) {
    LaunchedEffect(list, index) {
        if (index < 0) return@LaunchedEffect
        // A shorter window can move the return target outside the composed rows.
        snapshotFlow { list.layoutInfo.viewportSize }.collect { size ->
            val layout = list.layoutInfo
            if (size.height > 0 && index < layout.totalItemsCount && layout.visibleItemsInfo.none { it.index == index }) {
                list.scrollToItem(index)
            }
        }
    }
}

@Composable
internal fun DeckWordRowContent(
    word: String,
    isNew: Boolean,
    modifier: Modifier = Modifier,
    loadingEditor: Boolean = false
) {
    ListItem(
        modifier = modifier,
        headlineContent = { Text(word, style = MaterialTheme.typography.bodyLarge.headword) },
        trailingContent = when {
            loadingEditor -> { { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) } }
            isNew -> { { Text(stringResource(R.string.deck_cards_new), color = MaterialTheme.colorScheme.primary) } }
            else -> null
        },
        colors = GroupedListDefaults.itemColors()
    )
}
