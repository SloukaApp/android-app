package com.slouka.app.ui.views.cards

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    onOpen: ((DeckWordAnchor) -> Unit)?,
    modifier: Modifier = Modifier,
    isNew: Boolean = false,
    loadingEditor: Boolean = false,
    onMenuOpen: ((String, WordCardAnchor) -> Unit)? = null,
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
        onClick = {
            val coordinates = rowCoordinates?.takeIf { it.isAttached } ?: return@combinedClickable
            val origin = coordinates.localToScreen(Offset.Zero)
            if (origin.isSpecified) {
                val bounds = Rect(origin, Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()))
                onOpen(DeckWordAnchor(cardId, bounds, shape))
            }
        }
    )
    val flight = Modifier.deckRowFlight(opening, index, layoutDirection) { center }
    val textMotion = Modifier.deckRowTextMotion(opening, index)
    Box(modifier.then(measureRow).then(if (covered) Modifier.drawWithContent {} else Modifier)) {
        Surface(modifier = flight.then(click), shape = shape, color = container) {
            DeckWordRowContent(word, isNew, textMotion, loadingEditor)
        }
        if (menu != null) Box(Modifier.align(Alignment.CenterEnd)) { menu() }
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
