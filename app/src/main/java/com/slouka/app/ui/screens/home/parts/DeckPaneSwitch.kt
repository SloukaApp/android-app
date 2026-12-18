package com.slouka.app.ui.screens.home.parts

import androidx.compose.ui.geometry.Rect

internal class DeckPaneSwitch(
    val gathering: DeckStackMotion,
    var destination: DeckCardAnchor
)

internal fun deckGatherAnchor(
    id: String,
    viewport: Rect,
    reference: DeckCardAnchor,
    rowTop: Int?,
    rowHeight: Int?,
    above: Boolean
): DeckCardAnchor {
    val height = rowHeight?.toFloat() ?: reference.front.height
    val top = when {
        rowTop != null -> viewport.top + rowTop
        above -> viewport.top - height
        else -> viewport.bottom
    }
    val bounds = Rect(reference.front.left, top, reference.front.right, top + height)
    return DeckCardAnchor(id, bounds, bounds)
}
