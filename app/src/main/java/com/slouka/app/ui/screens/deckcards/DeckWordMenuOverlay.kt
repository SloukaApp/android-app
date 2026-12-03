package com.slouka.app.ui.screens.deckcards

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.addOutline
import com.slouka.app.ui.views.cards.CardMenuScrim
import com.slouka.app.ui.views.cards.WordCardAnchor

@Composable
internal fun DeckWordMenuOverlay(visible: Boolean, anchor: WordCardAnchor?, onDismiss: () -> Unit) {
    CardMenuScrim(visible, onDismiss) { outline, origin ->
        if (anchor != null) {
            val bounds = (anchor.currentBounds() ?: anchor.bounds).translate(-origin)
            outline.addOutline(anchor.shape.createOutline(bounds.size, layoutDirection, this))
            outline.translate(bounds.topLeft)
        }
    }
}
