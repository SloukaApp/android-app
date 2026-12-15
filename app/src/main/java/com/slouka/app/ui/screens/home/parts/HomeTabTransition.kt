package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset

internal const val HomeTabMotionMillis = 320

private val HomeTabMotion = tween<IntOffset>(HomeTabMotionMillis, easing = FastOutSlowInEasing)
private val HomeTabBackMotion = tween<IntOffset>(HomeTabMotionMillis, easing = LinearEasing)
private val DeckReturnTabMotion = tween<IntOffset>(DeckReturnMotionMillis, easing = Easing { fraction ->
    FastOutSlowInEasing.transform((fraction * DeckReturnMotionMillis / HomeTabMotionMillis).coerceIn(0f, 1f))
})

internal fun AnimatedContentTransitionScope<*>.homeTabTransition(
    from: Int,
    to: Int,
    openingDeck: Boolean = false,
    returningDeck: Boolean = false,
    isReturningPage: Boolean = false,
    titleTravel: Int? = null
): ContentTransform {
    if (from == to) return EnterTransition.None togetherWith ExitTransition.None

    val direction = if (to > from) SlideDirection.Start else SlideDirection.End
    val motion = when {
        returningDeck -> DeckReturnTabMotion
        isReturningPage -> HomeTabBackMotion
        else -> HomeTabMotion
    }
    val slideOffset: (Int) -> Int = { offset ->
        if (titleTravel == null || titleTravel == 0) offset else if (offset < 0) -titleTravel else titleTravel
    }

    val enter = if (openingDeck && titleTravel == null) EnterTransition.None
    else slideIntoContainer(direction, motion, slideOffset)
    val exit = if (returningDeck && titleTravel == null) ExitTransition.KeepUntilTransitionsFinished
    else slideOutOfContainer(direction, motion, slideOffset)
    return (enter togetherWith exit).apply {
        if (returningDeck && titleTravel == null) targetContentZIndex = -1f
    }
}
