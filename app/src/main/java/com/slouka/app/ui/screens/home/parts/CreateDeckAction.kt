package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.screens.home.model.DeckEditorViewState
import com.slouka.app.ui.screens.home.model.DecksViewEvent

private val DeckCreationShape = RoundedCornerShape(16.dp)

@Composable
internal fun CreateDeckAction(
    editor: DeckEditorViewState?,
    listState: LazyListState,
    enabled: Boolean,
    onEvent: (DecksViewEvent) -> Unit
) {
    val draft = editor?.takeUnless { it.isEditing }
    val expanded by remember(listState) {
        derivedStateOf { !listState.canScrollBackward || !listState.lastScrolledForward }
    }
    val label = stringResource(R.string.decks_add)
    val colors = MaterialTheme.colorScheme
    var buttonBounds by remember { mutableStateOf<Rect?>(null) }

    ExtendedFloatingActionButton(
        text = { Text(label, modifier = Modifier.clearAndSetSemantics {}) },
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        onClick = { if (enabled) onEvent(DecksViewEvent.OpenCreation) },
        expanded = expanded,
        shape = DeckCreationShape,
        containerColor = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        modifier = Modifier
            .semantics {
                contentDescription = label
                if (!enabled) disabled()
            }
            .onGloballyPositioned { coordinates ->
                val origin = coordinates.localToScreen(Offset.Zero)
                if (origin.isSpecified && coordinates.size.width > 0 && coordinates.size.height > 0) {
                    buttonBounds = Rect(origin, Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()))
                }
            }
    )

    if (draft != null) {
        DeckEditorDialog(draft, buttonBounds, DeckCreationShape, onEvent)
    }
}
