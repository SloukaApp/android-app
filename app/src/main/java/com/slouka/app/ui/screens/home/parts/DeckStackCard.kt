package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.ui.animations.visibleBoundsOnScreen
import com.slouka.app.ui.hints.FeatureHint
import com.slouka.app.ui.hints.HintAnchor
import com.slouka.app.ui.hints.LocalHints
import com.slouka.app.ui.views.buttons.DeleteMenuItem

private const val DeckCardsPerLayer = 10
private const val DeckMaxRearLayers = 4
internal val DeckCardShape = RoundedCornerShape(20.dp)
private val DeckLayerOffset = 4.dp
private val DeckTextMotion = tween<Float>(180)

@Composable
internal fun DeckStack(total: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val layerCount = if (total <= 1) {
        0
    } else {
        (1 + (total - 2) / DeckCardsPerLayer).coerceAtMost(DeckMaxRearLayers)
    }
    val stackDepth = DeckLayerOffset * layerCount
    Box(modifier.fillMaxWidth()) {
        for (depth in layerCount downTo 1) {
            val offset = DeckLayerOffset * depth
            val tint = lerp(
                colors.surfaceContainerHighest,
                colors.surfaceContainerLow,
                depth.toFloat() / DeckMaxRearLayers
            )
            Spacer(
                Modifier.matchParentSize()
                    .padding(start = 6.dp * depth, end = 4.dp * depth, top = offset, bottom = stackDepth - offset)
                    .background(tint, DeckCardShape)
            )
        }
        Box(Modifier.fillMaxWidth().padding(bottom = stackDepth)) { content() }
    }
}

@Composable
internal fun DeckStackCard(
    deck: Deck,
    modifier: Modifier,
    menuOpen: Boolean,
    enabled: Boolean,
    lift: State<Float>?,
    onOpen: (DeckCardAnchor?) -> Unit,
    onMenuOpen: (DeckCardAnchor) -> Unit,
    onAnchorChanged: ((DeckCardAnchor) -> Unit)?,
    onDismissMenu: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit = {},
    onShare: () -> Unit = {},
    selected: Boolean = false,
    showMenuHint: Boolean = false,
    anchorSpace: LayoutCoordinates? = null
) {
    val counts = deck.cardCounts
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) lerp(colors.surfaceContainerHighest, colors.primary, 0.20f) else colors.surfaceContainerHighest,
        animationSpec = tween(260),
        label = "selected_deck"
    )
    val menuLabel = stringResource(R.string.decks_menu, deck.name)
    var frontBounds by remember(anchorSpace) { mutableStateOf<Rect?>(null) }
    var stackBounds by remember(anchorSpace) { mutableStateOf<Rect?>(null) }
    fun anchorBounds(coordinates: LayoutCoordinates): Rect? {
        if (anchorSpace == null) return coordinates.visibleBoundsOnScreen()
        if (!anchorSpace.isAttached || !coordinates.isAttached) return null
        return anchorSpace.localBoundingBoxOf(coordinates, clipBounds = false).takeUnless { it.isEmpty }
    }
    fun currentAnchor(): DeckCardAnchor? {
        val front = frontBounds ?: return null
        val stack = stackBounds ?: return null
        return DeckCardAnchor(deck.id, front, stack)
    }
    val hints = LocalHints.current
    val openMenu: () -> Unit = {
        currentAnchor()?.let {
            hints?.discover(FeatureHint.DECK_MENU)
            onMenuOpen(it)
        }
    }

    DeckStack(counts.total, modifier.onGloballyPositioned {
        stackBounds = anchorBounds(it)
        onAnchorChanged?.let { consumer -> currentAnchor()?.let(consumer) }
    }) {
        Box(Modifier.fillMaxWidth().onGloballyPositioned {
            frontBounds = anchorBounds(it)
            onAnchorChanged?.let { consumer -> currentAnchor()?.let(consumer) }
        }) {
            Box(
                Modifier.fillMaxWidth()
                    .graphicsLayer { translationY = -DeckCardLift.toPx() * (lift?.value ?: 0f) }
                    .clip(DeckCardShape)
                    .semantics { if (selected) this.selected = true }
                    .combinedClickable(
                        enabled = enabled,
                        onClick = { onOpen(currentAnchor()) },
                        onLongClickLabel = menuLabel,
                        onLongClick = openMenu
                    )
            ) {
                ListItem(
                    headlineContent = {
                        Crossfade(deck.name, animationSpec = DeckTextMotion, label = "Deck name") { name ->
                            Text(name, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    supportingContent = { DeckCounts(counts) },
                    leadingContent = {
                        val icon = if (selected) R.drawable.ic_nav_decks_rounded_filled else R.drawable.ic_nav_decks_rounded_outline
                        Icon(painterResource(icon), contentDescription = null, tint = if (selected) colors.primary else colors.onSurfaceVariant)
                    },
                    trailingContent = { Spacer(Modifier.width(48.dp)) },
                    colors = ListItemDefaults.colors(containerColor = container)
                )
                if (showMenuHint && enabled) HintAnchor(FeatureHint.DECK_MENU)
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 16.dp)) {
                    IconButton(onClick = openMenu, enabled = enabled || menuOpen) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = menuLabel)
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = onDismissMenu,
                        modifier = Modifier.widthIn(min = 136.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.decks_edit_action)) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = onEdit
                        )
                        if (deck.visibility == DeckVisibility.BY_LINK) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.decks_share_link)) },
                                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                onClick = onShare
                            )
                        }
                        DeleteMenuItem(R.string.decks_delete, onDelete)
                    }
                }
            }
        }
    }
}

@Composable
internal fun DeckStackArtwork(
    deck: Deck,
    modifier: Modifier,
    onAnchorChanged: ((DeckCardAnchor) -> Unit)? = null
) {
    DeckStackCard(
        deck = deck,
        modifier = modifier.clearAndSetSemantics { hideFromAccessibility() },
        menuOpen = false,
        enabled = false,
        lift = null,
        onOpen = {},
        onMenuOpen = {},
        onAnchorChanged = onAnchorChanged,
        onDismissMenu = {},
        onEdit = {}
    )
}

@Composable
private fun DeckCounts(counts: DeckCardCounts) {
    val total = pluralStringResource(R.plurals.decks_card_count, counts.total, counts.total)
    val due = if (counts.due > 0) stringResource(R.string.decks_due_count, counts.due) else null
    val separator = stringResource(R.string.decks_count_separator)
    val dueStyle = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    val label = buildAnnotatedString {
        append(total)
        if (due != null) {
            append(separator)
            withStyle(dueStyle) { append(due) }
        }
    }
    Crossfade(label, animationSpec = DeckTextMotion, label = "Deck counts") { Text(it) }
}
