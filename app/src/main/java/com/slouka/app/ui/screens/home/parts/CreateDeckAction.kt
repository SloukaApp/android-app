package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.adaptive.DeckCreationPlacement
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.animations.visibleBoundsOnScreen
import com.slouka.app.ui.onboarding.OnboardingTarget
import com.slouka.app.ui.onboarding.onboardingTarget
import com.slouka.app.ui.screens.home.model.DeckEditorViewState
import com.slouka.app.ui.screens.home.model.DecksViewEvent
import com.slouka.app.ui.views.buttons.CreationFab
import com.slouka.app.ui.views.buttons.CreationFabShape
import com.slouka.app.ui.views.buttons.PrimaryButtonLabel
import com.slouka.app.ui.views.buttons.creationSource
import com.slouka.app.ui.views.buttons.rememberCreationMotion

@Composable
internal fun rememberCreateDeckAction(
    editor: DeckEditorViewState?,
    listState: LazyListState,
    onEvent: (DecksViewEvent) -> Unit
): @Composable (Boolean) -> Unit {
    val placement = currentAppWindowInfo().deckCreation
    val draft = editor?.takeUnless { it.isEditing }
    var bounds by remember(placement) { mutableStateOf<Rect?>(null) }
    val motion = rememberCreationMotion(draft != null, bounds != null)
    val shape = when (placement) {
        DeckCreationPlacement.FAB -> CreationFabShape
        DeckCreationPlacement.HEADER -> CircleShape
        DeckCreationPlacement.LIST -> DeckCardShape
    }

    // Keep the editor outside the lazy item so that it survives a change of layout.
    if (draft != null) DeckEditorDialog(draft, bounds, shape, onEvent, creationMotion = motion)

    return { enabled ->
        val source = Modifier.onboardingTarget(OnboardingTarget.CREATE).onGloballyPositioned { coordinates ->
            bounds = coordinates.visibleBoundsOnScreen()
        }
        val open = { onEvent(DecksViewEvent.OpenCreation) }
        val reveal = motion?.asState()
        when (placement) {
            DeckCreationPlacement.FAB -> CreationFab(
                label = R.string.decks_add,
                listState = listState,
                enabled = enabled,
                reveal = reveal,
                onClick = open,
                modifier = source
            )
            DeckCreationPlacement.HEADER -> FilledTonalIconButton(
                onClick = open,
                enabled = enabled,
                modifier = source.creationSource(reveal),
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.decks_add))
            }
            DeckCreationPlacement.LIST -> NewDeckRow(enabled, open, source.creationSource(reveal))
        }
    }
}

@Composable
private fun NewDeckRow(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.38f)
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp)
            .clip(DeckCardShape)
            .drawWithCache {
                val stroke = Stroke(
                    width = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))
                )
                val inset = stroke.width / 2f
                val radius = DeckCardShape.topStart.toPx(size, this) - inset
                onDrawBehind {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke.width, size.height - stroke.width),
                        cornerRadius = CornerRadius(radius),
                        style = stroke,
                        alpha = 0.65f
                    )
                }
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, tint = color)
        PrimaryButtonLabel(stringResource(R.string.decks_add))
    }
}
