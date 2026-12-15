package com.slouka.app.ui.screens.deckcards

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.res.stringResource
import com.slouka.app.R
import com.slouka.app.ui.views.buttons.DeleteMenuItem
import com.slouka.app.ui.views.cards.CardMenuScrim
import com.slouka.app.ui.views.cards.WordCardAnchor

@Composable
internal fun DeckWordMenu(expanded: Boolean, onDismiss: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.word_card_editor_edit)) },
            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
            onClick = onEdit
        )
        DeleteMenuItem(R.string.deck_card_delete, onDelete)
    }
}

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
