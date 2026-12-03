package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

@Composable
internal fun DeckMotionCover(opening: DeckStackMotion?, modifier: Modifier = Modifier) {
    var origin by remember { mutableStateOf(Offset.Unspecified) }
    val isReturning = opening?.isReturning == true
    LaunchedEffect(opening, isReturning) {
        if (!isReturning) opening?.raiseCover()
    }

    Box(modifier.onGloballyPositioned { origin = it.localToScreen(Offset.Zero) }) {
        val bounds = opening?.anchor?.stack
        if (opening != null && bounds != null && origin.isSpecified) {
            val width = with(LocalDensity.current) { bounds.width.toDp() }
            DeckStackCard(
                deck = opening.deck,
                modifier = Modifier
                    .absoluteOffset {
                        IntOffset((bounds.left - origin.x).roundToInt(), (bounds.top - origin.y).roundToInt())
                    }
                    .width(width)
                    .graphicsLayer {
                        alpha = opening.coverAlpha
                        translationY = -DeckCardLift.toPx() * opening.coverLift
                    }
                    .clearAndSetSemantics { hideFromAccessibility() },
                menuOpen = false,
                enabled = false,
                lift = null,
                onOpen = {},
                onMenuOpen = {},
                onAnchorChanged = null,
                onDismissMenu = {},
                onEdit = {}
            )
        }
    }
}
