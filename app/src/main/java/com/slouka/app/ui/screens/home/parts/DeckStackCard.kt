package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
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

private const val DeckCardsPerLayer = 10
private const val DeckMaxRearLayers = 4
internal val DeckCardShape = RoundedCornerShape(20.dp)
private val DeckLayerOffset = 4.dp
private val DeckTextMotion = tween<Float>(180)

@Composable
internal fun DeckStackCard(
    deck: Deck,
    modifier: Modifier,
    menuOpen: Boolean,
    canOpenMenu: Boolean,
    lift: State<Float>?,
    onMenuOpen: (DeckMenuAnchor) -> Unit,
    onAnchorChanged: ((DeckMenuAnchor) -> Unit)?,
    onDismissMenu: () -> Unit,
    onEdit: () -> Unit
) {
    val counts = deck.cardCounts
    val colors = MaterialTheme.colorScheme
    val layerCount = if (counts.total <= 1) {
        0
    } else {
        (1 + (counts.total - 2) / DeckCardsPerLayer).coerceAtMost(DeckMaxRearLayers)
    }
    val stackDepth = DeckLayerOffset * layerCount
    val menuLabel = stringResource(R.string.decks_menu, deck.name)
    val haptics = LocalHapticFeedback.current
    var frontBounds by remember { mutableStateOf<Rect?>(null) }
    var stackBounds by remember { mutableStateOf<Rect?>(null) }
    fun publishAnchor(consumer: (DeckMenuAnchor) -> Unit): Boolean {
        val front = frontBounds ?: return false
        val stack = stackBounds ?: return false
        consumer(DeckMenuAnchor(deck.id, front, stack))
        return true
    }
    val openMenu = { publishAnchor(onMenuOpen) }
    val openMenuWithHaptics by rememberUpdatedState(newValue = {
        if (openMenu()) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    })

    Box(modifier.fillMaxWidth().onGloballyPositioned {
        stackBounds = it.visibleBoundsOnScreen()
        onAnchorChanged?.let { consumer -> publishAnchor(consumer) }
    }) {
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
        Box(Modifier.fillMaxWidth().padding(bottom = stackDepth).onGloballyPositioned {
            frontBounds = it.visibleBoundsOnScreen()
            onAnchorChanged?.let { consumer -> publishAnchor(consumer) }
        }) {
            val longPress = if (canOpenMenu) {
                Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { openMenuWithHaptics() }) }
                    .semantics { onLongClick(label = menuLabel, action = openMenu) }
            } else Modifier
            Box(
                Modifier.fillMaxWidth()
                    .graphicsLayer { translationY = -DeckCardLift.toPx() * (lift?.value ?: 0f) }
                    .clip(DeckCardShape)
                    .then(longPress)
            ) {
                ListItem(
                    headlineContent = {
                        Crossfade(deck.name, animationSpec = DeckTextMotion, label = "Deck name") { name ->
                            Text(name, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    supportingContent = { DeckCounts(counts) },
                    leadingContent = {
                        Icon(painterResource(R.drawable.ic_nav_decks_rounded_outline), contentDescription = null)
                    },
                    trailingContent = { Spacer(Modifier.width(48.dp)) },
                    colors = ListItemDefaults.colors(containerColor = colors.surfaceContainerHighest)
                )
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 16.dp)) {
                    IconButton(onClick = { openMenu() }, enabled = canOpenMenu || menuOpen) {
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
                    }
                }
            }
        }
    }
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

private fun LayoutCoordinates.visibleBoundsOnScreen(): Rect? {
    val origin = localToScreen(Offset.Zero)
    if (!origin.isSpecified) return null
    val bounds = boundsInWindow()
    return bounds.takeUnless { it.isEmpty }?.translate(origin - positionInWindow())
}
