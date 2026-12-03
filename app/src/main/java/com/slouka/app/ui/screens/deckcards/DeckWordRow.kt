package com.slouka.app.ui.screens.deckcards

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.slouka.app.R
import com.slouka.app.decks.DeckCard
import com.slouka.app.ui.screens.home.parts.DeckCardLift
import com.slouka.app.ui.screens.home.parts.DeckStackMotion
import com.slouka.app.ui.views.buttons.DeleteMenuItem
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.cards.wordCardAnchor
import com.slouka.app.ui.views.settings.GroupedListDefaults
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun DeckWordRow(
    card: DeckCard,
    shape: RoundedCornerShape,
    index: Int,
    opening: DeckStackMotion?,
    covered: Boolean,
    loadingEditor: Boolean,
    menuOpen: Boolean,
    onOpen: ((DeckWordAnchor) -> Unit)?,
    onMenuOpen: (String, WordCardAnchor) -> Unit,
    onDismissMenu: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var center by remember(opening) { mutableStateOf(Offset.Unspecified) }
    var rowCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val container = GroupedListDefaults.containerColor()
    val layoutDirection = LocalLayoutDirection.current
    val measureRow = Modifier.onGloballyPositioned { coordinates ->
        rowCoordinates = coordinates
        if (opening != null) {
            center = coordinates.localToScreen(Offset(coordinates.size.width / 2f, coordinates.size.height / 2f))
        }
    }
    val click = if (onOpen == null) Modifier else Modifier.combinedClickable(
        onClickLabel = stringResource(R.string.deck_card_details_open),
        onLongClickLabel = stringResource(R.string.deck_card_open_menu),
        onLongClick = { rowCoordinates?.wordCardAnchor(container, shape)?.let { onMenuOpen(card.id, it) } },
        onClick = {
            val coordinates = rowCoordinates?.takeIf { it.isAttached } ?: return@combinedClickable
            val origin = coordinates.localToScreen(Offset.Zero)
            if (origin.isSpecified) {
                val bounds = Rect(origin, Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()))
                onOpen(DeckWordAnchor(card.id, bounds, shape))
            }
        }
    )
    val flight = if (opening == null) Modifier else Modifier.graphicsLayer {
        val progress = opening.rowProgress(index)
        val source = opening.anchor.front
        alpha = if (center.isSpecified || opening.isReturning) (progress * 5f).coerceAtMost(1f) else 0f
        if (center.isSpecified && size.width > 0f && size.height > 0f) {
            val side = if ((opening.rowOrder(index) % 2 == 0) == (layoutDirection == LayoutDirection.Ltr)) -1f else 1f
            val arc = sin(progress * PI).toFloat()
            val lift = DeckCardLift.toPx() * opening.coverLift
            translationX = (source.center.x - center.x) * (1f - progress) + side * 16.dp.toPx() * arc
            translationY = (source.center.y - center.y - lift) * (1f - progress) - 24.dp.toPx() * arc
            rotationZ = side * 6f * arc
            scaleX = lerp((0.94f * source.width / size.width).coerceIn(0.5f, 1.15f), 1f, progress)
            scaleY = lerp((0.9f * source.height / size.height).coerceIn(0.5f, 1.35f), 1f, progress)
        }
    }
    val textMotion = if (opening == null) Modifier else Modifier.graphicsLayer {
        alpha = ((opening.rowProgress(index) - 0.58f) / 0.37f).coerceIn(0f, 1f)
    }
    Box(modifier.then(measureRow).then(if (covered) Modifier.drawWithContent {} else Modifier)) {
        DeckWordCard(card, shape, modifier = flight.then(click), textModifier = textMotion, loadingEditor = loadingEditor)
        Box(Modifier.align(Alignment.CenterEnd)) {
            DropdownMenu(expanded = menuOpen, onDismissRequest = onDismissMenu) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.word_card_editor_edit)) },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                    onClick = { onEdit(card.id) }
                )
                DeleteMenuItem(R.string.deck_card_delete) { onDelete(card.id) }
            }
        }
    }
}

@Composable
private fun DeckWordCard(
    card: DeckCard,
    shape: Shape,
    modifier: Modifier = Modifier,
    textModifier: Modifier = Modifier,
    loadingEditor: Boolean = false
) {
    Surface(modifier = modifier, shape = shape, color = GroupedListDefaults.containerColor()) {
        DeckWordRowContent(card, textModifier, loadingEditor)
    }
}

@Composable
internal fun DeckWordRowContent(card: DeckCard, modifier: Modifier = Modifier, loadingEditor: Boolean = false) {
    ListItem(
        modifier = modifier,
        headlineContent = { Text(card.word) },
        trailingContent = when {
            loadingEditor -> { { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) } }
            card.isNew -> { { Text(stringResource(R.string.deck_cards_new), color = MaterialTheme.colorScheme.primary) } }
            else -> null
        },
        colors = GroupedListDefaults.itemColors()
    )
}
