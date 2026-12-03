package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import com.slouka.app.R
import com.slouka.app.ui.screens.home.model.DecksViewEvent
import com.slouka.app.ui.screens.home.model.DecksViewState
import com.slouka.app.ui.views.cards.CardMenuScrim
import com.slouka.app.ui.views.dialogs.DeleteConfirmationDialog

@Composable
internal fun DeckManagementOverlay(
    state: DecksViewState,
    anchor: DeckCardAnchor?,
    lift: Animatable<Float, AnimationVector1D>,
    onEvent: (DecksViewEvent) -> Unit
) {
    val editor = state.editor?.takeIf { it.isEditing }
    val deletion = state.deckDeletion
    val focused = state.menuDeckId != null || editor != null || deletion != null
    CardMenuScrim(visible = focused, onDismiss = { onEvent(DecksViewEvent.DismissMenu) }) { outline, origin ->
        if (anchor != null) {
            val radius = CornerRadius(DeckCardShape.topStart.toPx(size, this))
            val liftOffset = Offset(0f, DeckCardLift.toPx() * lift.value)
            outline.addRoundRect(RoundRect(anchor.stack.translate(-origin), radius))
            outline.addRoundRect(RoundRect(anchor.front.translate(-origin - liftOffset), radius))
        }
    }

    if (editor != null) {
        DeckEditorDialog(editor, anchor?.takeIf { it.id == editor.deckId }?.front, DeckCardShape, onEvent, lift)
    }
    if (deletion != null) {
        DeleteConfirmationDialog(
            state = deletion,
            title = R.string.decks_delete_title,
            message = R.string.decks_delete_message,
            onDismiss = { onEvent(DecksViewEvent.DismissDeckDeletion) },
            onConfirm = { onEvent(DecksViewEvent.ConfirmDeckDeletion) }
        )
    }
}
