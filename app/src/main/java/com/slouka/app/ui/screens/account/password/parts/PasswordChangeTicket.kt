package com.slouka.app.ui.screens.account.password.parts

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.slouka.app.R
import com.slouka.app.ui.animations.animationDelay
import kotlin.time.Duration.Companion.milliseconds

private val TicketShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
private val StubShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
private val NotchRadius = 6.dp
private val PerforationStretch = 7.dp
private const val TearEnd = 0.46f

@Composable
internal fun PasswordChangeTicket(
    isTensioned: Boolean,
    isTearing: Boolean,
    onSuccessFinished: () -> Unit,
    modifier: Modifier = Modifier,
    currentPassword: @Composable ColumnScope.() -> Unit,
    newPassword: @Composable ColumnScope.() -> Unit
) {
    val tension = animateFloatAsState(
        targetValue = if (isTensioned) 1f else 0f,
        animationSpec = tween(210, easing = FastOutSlowInEasing),
        label = "password_ticket_tension"
    )
    val tear = remember { Animatable(0f) }
    val fields = remember { Animatable(1f) }
    val confirmation = remember { Animatable(0f) }
    val finish by rememberUpdatedState(onSuccessFinished)

    LaunchedEffect(isTearing) {
        if (isTearing) {
            fields.animateTo(0f, tween(140))
            tear.animateTo(1f, tween(430, easing = FastOutSlowInEasing))
            confirmation.animateTo(1f, tween(190))
            animationDelay(160.milliseconds)
            finish()
        }
    }

    val colors = MaterialTheme.colorScheme
    val fieldVisibility = Modifier
        .then(if (isTearing) Modifier.clearAndSetSemantics { hideFromAccessibility() } else Modifier)
        .graphicsLayer { alpha = fields.value }
        .animateContentSize(tween(210, easing = FastOutSlowInEasing))

    Column(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .graphicsLayer {
                    val flight = ((tear.value - TearEnd) / (1f - TearEnd)).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(1f, 1f)
                    rotationZ = 0.9f * tear.value + 5f * flight
                    translationX = -16.dp.toPx() * flight
                    translationY = -(PerforationStretch.toPx() * tension.value + 64.dp.toPx() * flight)
                    alpha = 1f - ((flight - 0.15f) / 0.85f).coerceIn(0f, 1f)
                    shadowElevation = 4.dp.toPx() * tear.value * alpha
                    shape = TicketShape
                }
                .clip(TicketShape)
                .ticketPaper(colors.surfaceContainerHigh, isUpper = true)
        ) {
            Column(Modifier.then(fieldVisibility).padding(horizontal = 18.dp, vertical = 20.dp), content = currentPassword)
        }

        Box(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationY = 4.dp.toPx() * confirmation.value }
                .ticketPerforation(
                    paper = colors.surfaceContainerHigh,
                    stretchedPaper = colors.surfaceContainerHighest,
                    lineColor = colors.outlineVariant,
                    tension = tension,
                    tear = tear.asState()
                )
                .clip(StubShape)
                .ticketPaper(colors.surfaceContainerHigh, isUpper = false)
        ) {
            Column(Modifier.then(fieldVisibility).padding(horizontal = 18.dp, vertical = 20.dp), content = newPassword)
            if (isTearing && confirmation.value > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(52.dp)
                        .graphicsLayer {
                            alpha = confirmation.value
                            scaleX = 0.88f + 0.12f * alpha
                            scaleY = scaleX
                        }
                        .background(colors.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.password_change_success),
                        tint = colors.onPrimaryContainer
                    )
                }
            }
        }
    }
}

private fun Modifier.ticketPaper(color: Color, isUpper: Boolean): Modifier = drawWithCache {
    val radius = NotchRadius.toPx()
    val seam = if (isUpper) size.height else 0f
    val notches = Path().apply {
        addOval(Rect(Offset(0f, seam), radius))
        addOval(Rect(Offset(size.width, seam), radius))
    }
    onDrawWithContent {
        clipPath(notches, ClipOp.Difference) {
            drawRect(color)
            this@onDrawWithContent.drawContent()
        }
    }
}

private fun Modifier.ticketPerforation(
    paper: Color,
    stretchedPaper: Color,
    lineColor: Color,
    tension: State<Float>,
    tear: State<Float>
): Modifier = drawWithCache {
    val radius = NotchRadius.toPx()
    val right = size.width - radius
    val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))

    onDrawWithContent {
        drawContent()
        val fraction = (tear.value / TearEnd).coerceIn(0f, 1f)
        val left = radius + (right - radius) * fraction
        if (left < right) {
            val height = PerforationStretch.toPx() * tension.value
            drawRect(
                color = lerp(paper, stretchedPaper, 0.55f * tension.value),
                topLeft = Offset(left, -height),
                size = Size(right - left, height)
            )
            val lineY = 0.75.dp.toPx() - height * 0.5f
            val strokeWidth = 1.dp.toPx() + height * 0.4f
            // Keep the perforation pattern fixed as the connected part gets narrower.
            clipRect(left = left, top = -height - strokeWidth) {
                drawLine(
                    color = lineColor,
                    start = Offset(radius, lineY),
                    end = Offset(right, lineY),
                    strokeWidth = strokeWidth,
                    pathEffect = dash
                )
            }
        }
    }
}
