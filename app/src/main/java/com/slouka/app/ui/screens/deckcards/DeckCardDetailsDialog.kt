package com.slouka.app.ui.screens.deckcards

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.slouka.app.R
import com.slouka.app.decks.DeckCardDetails
import com.slouka.app.ui.UiText
import com.slouka.app.ui.animations.PredictiveBackAnimation
import com.slouka.app.ui.screens.deckcards.model.DeckCardDetailsViewState
import com.slouka.app.ui.screens.deckcards.model.DeckCardsViewEvent
import com.slouka.app.ui.screens.home.parts.centerOnScreen
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.cards.WordCardContent
import com.slouka.app.ui.views.cards.WordCardShape
import com.slouka.app.ui.views.cards.wordCardAnchor
import com.slouka.app.ui.views.dialogs.DialogHorizontalMargin
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val DeckCardDetailsOpenMillis = 390
private const val DeckCardDetailsCloseMillis = 290
private const val DeckCardDetailsLoadingDelayMillis = 400L
private const val DeckCardDetailsTitleFadeEnd = 0.57f
private val DeckCardDetailsEasing = CubicBezierEasing(0.35f, 0.08f, 0.24f, 1f)

@Composable
internal fun DeckCardDetailsDialog(
    state: DeckCardDetailsViewState,
    source: DeckWordAnchor?,
    onReady: () -> Unit,
    onEvent: (DeckCardsViewEvent) -> Unit,
    onEdit: (DeckCardDetails, WordCardAnchor?) -> Unit,
    editor: @Composable () -> Unit
) {
    val motion = remember { Animatable(if (source == null && !state.isClosing) 1f else 0f) }
    val dispatch by rememberUpdatedState(onEvent)
    val readyToCover by rememberUpdatedState(onReady)
    val dismiss = { dispatch(DeckCardsViewEvent.DismissCardDetails) }

    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            dismissOnBackPress = !state.isClosing,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val window = (LocalView.current.parent as DialogWindowProvider).window
        SideEffect {
            window.setDimAmount(0f)
            window.setWindowAnimations(0)
        }

        val colors = MaterialTheme.colorScheme
        val density = LocalDensity.current
        val startToEnd = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
        val cardShape = remember { WordCardShape() }
        var cardCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
        var targetCenter by remember { mutableStateOf(Offset.Unspecified) }
        val positioned = targetCenter.isSpecified
        val showSource by remember { derivedStateOf { motion.value < DeckCardDetailsTitleFadeEnd } }
        val fullyOpen by remember { derivedStateOf { motion.value == 1f } }
        val details = state.details
        val waiting = details == null && state.loadError == null
        val bodyOpacity = remember(waiting) { Animatable(0f) }
        LaunchedEffect(bodyOpacity) {
            if (waiting) delay(DeckCardDetailsLoadingDelayMillis)
            bodyOpacity.animateTo(1f, tween(180))
        }
        PredictiveBackAnimation(positioned && !state.isClosing, motion, dismiss)
        LaunchedEffect(positioned, state.isClosing) {
            if (positioned) {
                readyToCover()
                val duration = if (state.isClosing) (DeckCardDetailsCloseMillis * motion.value).roundToInt()
                else DeckCardDetailsOpenMillis
                motion.animateTo(if (state.isClosing) 0f else 1f, tween(duration, easing = DeckCardDetailsEasing))
                if (state.isClosing) dispatch(DeckCardsViewEvent.CardDetailsClosed)
            }
        }

        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.matchParentSize()
                    .drawBehind { drawRect(colors.scrim, alpha = 0.54f * motion.value) }
                    .pointerInput(Unit) { detectTapGestures { dismiss() } }
            )
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(DialogHorizontalMargin)) {
                val cardWidth = maxWidth
                val cardHeight = maxHeight * 0.80f
                Box(
                    Modifier.fillMaxSize().onGloballyPositioned { targetCenter = it.centerOnScreen() },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.onGloballyPositioned { cardCoordinates = it }.graphicsLayer {
                            val progress = motion.value
                            clip = true
                            shape = if (progress < 1f && source != null) WordCardShape(source.shape, progress) else cardShape
                            shadowElevation = 8.dp.toPx() * motionWindow(progress, 0f, 0.65f)
                            if (source == null) {
                                alpha = progress
                                translationY = 16.dp.toPx() * (1f - progress)
                            } else if (positioned) {
                                alpha = 1f
                                val offset = (source.bounds.center - targetCenter) * (1f - progress)
                                val lift = 12.dp.toPx() * 4f * progress * (1f - progress)
                                translationX = offset.x
                                translationY = offset.y - lift
                            } else alpha = 0f
                        }
                            .background(colors.surfaceContainerHigh)
                            .layout { measurable, constraints ->
                                val content = measurable.measure(constraints)
                                val progress = motion.value
                                val width = source?.let {
                                    constraints.constrainWidth(lerp(it.bounds.width, content.width.toFloat(), progress).roundToInt())
                                } ?: content.width
                                val height = source?.let {
                                    constraints.constrainHeight(lerp(it.bounds.height, content.height.toFloat(), progress).roundToInt())
                                } ?: content.height
                                layout(width, height) {
                                    // The container opens around the content at its original text size.
                                    content.place((width - content.width) / 2, 0)
                                }
                            }
                            .width(cardWidth)
                            .heightIn(max = cardHeight)
                    ) {
                        CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
                            WordCardContent(
                                title = details?.card?.word ?: state.card.word,
                                meanings = details?.meanings.orEmpty(),
                                note = details?.note,
                                modifier = Modifier.fillMaxWidth()
                                    .animateContentSize(tween(260, easing = FastOutSlowInEasing), Alignment.TopCenter)
                                    .graphicsLayer {
                                        if (source != null) alpha = titleReveal(motion.value)
                                    },
                                detailsModifier = Modifier.graphicsLayer {
                                    val reveal = bodyOpacity.value * motionWindow(motion.value, 0.48f, 0.92f)
                                    alpha = reveal
                                    translationY = 5.dp.toPx() * (1f - reveal)
                                },
                                status = if (details == null) {
                                    { CardDetailsStatus(state.loadError) { dispatch(DeckCardsViewEvent.RetryCardDetails) } }
                                } else null
                            ) {
                                Row {
                                    if (details != null) {
                                        IconButton(
                                            onClick = { onEdit(details, cardCoordinates?.wordCardAnchor(colors.surfaceContainerHigh)) },
                                            enabled = fullyOpen && !state.isClosing
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.word_card_editor_edit))
                                        }
                                    }
                                    IconButton(onClick = dismiss, enabled = !state.isClosing) {
                                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.deck_card_details_close))
                                    }
                                }
                            }
                        }
                        if (source != null && showSource) {
                            Box(Modifier.matchParentSize(), contentAlignment = Alignment.TopCenter) {
                                DeckWordRowContent(
                                    card = state.card,
                                    modifier = Modifier.wrapContentWidth(unbounded = true)
                                        .width(with(density) { source.bounds.width.toDp() })
                                        .graphicsLayer {
                                            val reveal = titleReveal(motion.value)
                                            alpha = 1f - reveal
                                            translationX = startToEnd * 12.dp.toPx() * reveal
                                            translationY = 9.dp.toPx() * reveal
                                        }
                                        .clearAndSetSemantics { hideFromAccessibility() }
                                )
                            }
                        }
                    }
                }
            }
        }
        if (positioned) editor()
    }
}

private fun titleReveal(progress: Float): Float = motionWindow(progress, 0.22f, DeckCardDetailsTitleFadeEnd)

private fun motionWindow(progress: Float, start: Float, end: Float): Float {
    val fraction = ((progress - start) / (end - start)).coerceIn(0f, 1f)
    return fraction * fraction * (3f - 2f * fraction)
}

@Composable
private fun CardDetailsStatus(error: UiText?, onRetry: () -> Unit) {
    if (error == null) {
        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(24.dp))
        }
    } else {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(error.resolve(), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.decks_retry)) }
        }
    }
}
