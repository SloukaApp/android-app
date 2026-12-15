package com.slouka.app.ui.screens.activity

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

internal suspend fun Animatable<Float, AnimationVector1D>.turnCalendarPage(opening: Boolean, backwards: Boolean) {
    val duration = if (opening) 1100 else 820
    fun angle(value: Float) = if (backwards) 360f - value else value

    // Give the visible faces more time than the part of the turn beyond the binding.
    animateTo(angle(360f), keyframes {
        durationMillis = duration
        delayMillis = if (opening) 180 else 0
        angle(0f) at 0 using CubicBezierEasing(0.2f, 0f, 0.65f, 0.62f)
        angle(90f) at duration * 2 / 5 using CubicBezierEasing(0.36f, 0.1f, 0.64f, 0.9f)
        angle(270f) at duration * 3 / 5 using CubicBezierEasing(0.35f, 0.38f, 0.8f, 1f)
    })
}

internal fun Modifier.calendarStackMotion(rtl: Boolean, angle: () -> Float): Modifier = graphicsLayer {
    val spread = sin(angle() * PI / 360).toFloat()
    transformOrigin = TransformOrigin(if (rtl) 0f else 1f, 0.5f)
    scaleX = 1f - 0.12f * spread
    scaleY = scaleX
}

internal fun Modifier.calendarPageTurn(rtl: Boolean, cover: Boolean, paper: Color, angle: () -> Float): Modifier = graphicsLayer {
    val degrees = angle()
    val direction = if (rtl) -1f else 1f
    transformOrigin = TransformOrigin(if (rtl) 1f else 0f, 0.5f)
    rotationY = -direction * degrees
    cameraDistance = 22f * density
    shadowElevation = 10.dp.toPx() * abs(sin(degrees * PI / 180)).toFloat()

    // The free corner dips below the stack as the sheet slips beneath it.
    val insertion = ((degrees - 270f) / 90f).coerceIn(0f, 1f)
    rotationZ = direction * 5f * sin(insertion * PI).toFloat()
    translationY = (if (cover) 12.dp else 6.dp).toPx() * insertion
    shape = CalendarPaperShape
    clip = true
}.calendarPaperShade(angle, paper)

internal fun Modifier.calendarPaperShade(
    angle: () -> Float = { 0f },
    paper: Color = Color.Transparent
): Modifier = drawWithCache {
    val rtl = layoutDirection == LayoutDirection.Rtl
    val start = if (rtl) size.width else 0f
    val end = size.width - start
    val spine = Brush.horizontalGradient(
        0f to Color.Black.copy(alpha = 0.12f),
        0.06f to Color.Black.copy(alpha = 0.04f),
        0.12f to Color.Transparent,
        1f to Color.Transparent,
        startX = start,
        endX = end
    )
    val highlight = Brush.horizontalGradient(
        0f to Color.Black.copy(alpha = 0.22f),
        0.55f to Color.White.copy(alpha = 0.15f),
        1f to Color.Black.copy(alpha = 0.10f),
        startX = start,
        endX = end
    )
    onDrawWithContent {
        val degrees = angle()
        if (degrees > 90f) drawRect(paper) else drawContent()
        drawRect(spine)
        val amount = abs(sin(degrees * PI / 180)).toFloat()
        if (amount > 0f) drawRect(highlight, alpha = amount)
    }
}
