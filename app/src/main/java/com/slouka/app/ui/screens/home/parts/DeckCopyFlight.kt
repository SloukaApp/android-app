package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.slouka.app.decks.Deck
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Stable
internal class DeckCopyFlight(val deck: Deck, val source: Rect) {
    var target by mutableStateOf<Rect?>(null)
}

@Composable
internal fun DeckCopyOverlay(flight: DeckCopyFlight, origin: Offset, modifier: Modifier = Modifier, onFinished: () -> Unit) {
    val landed by rememberUpdatedState(onFinished)
    val travel = remember(flight) { Animatable(0f) }
    val opacity = remember(flight) { Animatable(1f) }
    LaunchedEffect(flight) {
        val target = withTimeoutOrNull(1_500) { snapshotFlow { flight.target }.filterNotNull().first() }
        if (target != null) travel.animateTo(1f, tween(370, easing = FastOutSlowInEasing))
        else opacity.animateTo(0f, tween(180))
        landed()
    }

    Box(modifier) {
        if (origin.isSpecified) {
            val width = with(LocalDensity.current) { flight.source.width.toDp() }
            DeckStackArtwork(
                deck = flight.deck,
                modifier = Modifier.absoluteOffset {
                    val bounds = lerp(flight.source, flight.target ?: flight.source, travel.value)
                    IntOffset((bounds.left - origin.x).roundToInt(), (bounds.top - origin.y).roundToInt())
                }.width(width).graphicsLayer {
                    val bounds = lerp(flight.source, flight.target ?: flight.source, travel.value)
                    val arc = sin(travel.value * PI).toFloat()
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = bounds.width / flight.source.width
                    scaleY = bounds.height / flight.source.height
                    translationY = -12.dp.toPx() * arc
                    rotationZ = -2f * arc
                    alpha = opacity.value
                }
            )
        }
    }
}
