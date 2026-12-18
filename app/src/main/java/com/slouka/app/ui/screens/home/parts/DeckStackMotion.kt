package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.slouka.app.decks.Deck
import com.slouka.app.ui.animations.PredictiveBackPreviewFraction
import kotlin.math.roundToInt

private const val DeckCoverFadeMillis = 150
private const val DeckCardFlightMillis = 390
private const val DeckCardStaggerMillis = 26
private const val DeckCardMaxDelayMillis = 180
private const val DeckCardGestureApproach = 0.085f
internal const val DeckReturnMotionMillis = DeckCardFlightMillis + DeckCardMaxDelayMillis + 30

@Stable
internal class DeckStackMotion(val deck: Deck, anchor: DeckCardAnchor, returningRows: IntRange? = null) {
    var anchor by mutableStateOf(anchor)
    private var returnProgress by mutableStateOf<State<Float>?>(null)
    private var returnStartedByGesture by mutableStateOf(false)
    private val lift = Animatable(if (returningRows != null) 1f else 0f)
    private var visibleRows by mutableStateOf(returningRows)
    private val elapsed = Animatable(if (returningRows != null) this.durationMillis.toFloat() else 0f)

    val isReturning: Boolean get() = this.returnProgress != null
    val canResumeOpening: Boolean = returningRows == null
    val cardsVisibility: Float get() = this.returnProgress?.value ?: 1f
    private val playhead: Float get() = this.elapsed.value * this.cardsVisibility

    private val durationMillis: Int
        get() = visibleRows?.takeUnless { it.isEmpty() }?.let { DeckCardFlightMillis + this.rowDelay(it.last) }
            ?: HomeTabMotionMillis

    val coverAlpha: Float
        get() = 1f - (this.playhead / DeckCoverFadeMillis).coerceIn(0f, 1f)

    val coverLift: Float
        get() {
            val remaining = this.returnProgress?.value ?: return this.lift.value
            val duration = this.elapsed.value.takeIf { it > 0f } ?: DeckReturnMotionMillis.toFloat()
            val lowerFraction = remaining * duration / minOf(duration, DeckCoverFadeMillis.toFloat())
            return this.lift.value * FastOutSlowInEasing.transform(lowerFraction.coerceIn(0f, 1f))
        }

    fun rowOrder(index: Int): Int = (index - (visibleRows?.first ?: index)).coerceAtLeast(0)

    fun rowProgress(index: Int): Float {
        val rows = visibleRows ?: return 0f
        if (index !in rows) return 1f
        val fraction = (this.playhead - this.rowDelay(index)) / DeckCardFlightMillis
        val progress = FastOutSlowInEasing.transform(fraction.coerceIn(0f, 1f))
        if (!this.returnStartedByGesture) return progress

        // Start moving the visible rows before the stagger reaches them on the return timeline.
        val preview = ((1f - this.cardsVisibility) / PredictiveBackPreviewFraction).coerceIn(0f, 1f)
        return progress * (1f - DeckCardGestureApproach * FastOutSlowInEasing.transform(preview))
    }

    suspend fun reveal(rows: IntRange) {
        this.visibleRows = rows
        val duration = this.durationMillis
        val remaining = (duration - this.elapsed.value).roundToInt().coerceAtLeast(0)
        this.elapsed.animateTo(duration.toFloat(), tween(remaining, easing = LinearEasing))
    }

    suspend fun raiseCover() {
        this.lift.animateTo(1f, tween(130, easing = FastOutSlowInEasing))
    }

    fun startReturn(progress: State<Float>, fromGesture: Boolean) {
        this.returnStartedByGesture = fromGesture
        this.returnProgress = progress
    }

    suspend fun gather() {
        val progress = Animatable(1f)
        this.startReturn(progress.asState(), fromGesture = false)
        // When a second deck is tapped mid-flight, retrace only the part already travelled.
        progress.animateTo(0f, tween(this.elapsed.value.roundToInt(), easing = LinearEasing))
    }

    fun resumeOpening() {
        this.returnStartedByGesture = false
        this.returnProgress = null
    }

    private fun rowDelay(index: Int): Int {
        val intervals = (visibleRows?.let { it.last - it.first } ?: 0).coerceAtLeast(1)
        val stagger = minOf(DeckCardStaggerMillis.toFloat(), DeckCardMaxDelayMillis.toFloat() / intervals)
        return (this.rowOrder(index) * stagger).roundToInt()
    }
}

internal fun LazyListState.visibleCardRows(indices: IntRange): IntRange {
    val visible = this.layoutInfo.visibleItemsInfo.filter { it.index in indices }
    return visible.firstOrNull()?.let { it.index..visible.last().index } ?: IntRange.EMPTY
}
