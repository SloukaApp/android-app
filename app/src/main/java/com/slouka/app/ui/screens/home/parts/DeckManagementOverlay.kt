package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.screens.home.model.DecksViewEvent
import com.slouka.app.ui.screens.home.model.DecksViewState

@Composable
internal fun DeckManagementOverlay(
    state: DecksViewState,
    anchor: DeckMenuAnchor?,
    lift: Animatable<Float, AnimationVector1D>,
    onEvent: (DecksViewEvent) -> Unit
) {
    val editor = state.editor?.takeIf { it.isEditing }
    val focused = state.menuDeckId != null || editor != null
    val opacity by animateFloatAsState(if (focused) 1f else 0f, tween(180), label = "Deck menu dim")
    val dispatch by rememberUpdatedState(onEvent)
    var origin by remember { mutableStateOf(Offset.Unspecified) }
    val scrim = MaterialTheme.colorScheme.scrim

    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { origin = it.localToScreen(Offset.Zero) }
            .then(if (focused) Modifier.pointerInput(Unit) {
                detectTapGestures { dispatch(DecksViewEvent.DismissMenu) }
            } else Modifier)
            .drawWithCache {
                val outline = Path()
                val radius = CornerRadius(DeckCardShape.topStart.toPx(size, this))
                val liftDistance = DeckCardLift.toPx()
                onDrawBehind {
                    val alpha = 0.40f * opacity
                    if (alpha > 0f) {
                        if (anchor == null || !origin.isSpecified) {
                            drawRect(scrim, alpha = alpha)
                        } else {
                            val stack = anchor.stack.translate(-origin)
                            val front = anchor.front.translate(-origin - Offset(0f, liftDistance * lift.value))
                            outline.reset()
                            outline.addRoundRect(RoundRect(stack, radius))
                            outline.addRoundRect(RoundRect(front, radius))
                            clipPath(outline, ClipOp.Difference) { drawRect(scrim, alpha = alpha) }
                        }
                    }
                }
            }
    )

    if (editor != null) {
        DeckEditorDialog(editor, anchor?.takeIf { it.id == editor.deckId }?.front, DeckCardShape, onEvent, lift)
    }
}
