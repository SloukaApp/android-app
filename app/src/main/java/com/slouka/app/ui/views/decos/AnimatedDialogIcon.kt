package com.slouka.app.ui.views.decos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.theme.LocalDynamicAnimations
import com.slouka.app.ui.theme.SloukaTheme
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun AnimatedDialogIcon(hero: DialogHero, modifier: Modifier = Modifier) {
    val animate = LocalDynamicAnimations.current && !LocalInspectionMode.current
    val progress = remember(hero, animate) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(progress) {
        if (animate) progress.animateTo(1f, tween(680, delayMillis = 60, easing = LinearEasing))
    }

    val icon = modifier.size(32.dp).graphicsLayer {
        val fraction = progress.value
        val enter = FastOutSlowInEasing.transform((fraction / 0.4f).coerceAtMost(1f))
        alpha = enter
        scaleX = 0.8f + 0.2f * enter
        scaleY = scaleX
        when (hero) {
            DialogHero.FINISH -> {
                transformOrigin = TransformOrigin(0.25f, 0.84f)
                rotationZ = 15f * sin(2 * PI * fraction).toFloat() * (1f - fraction)
            }
            DialogHero.LANGUAGE -> rotationZ = -32f * (1f - enter) + 7f * pulse(fraction)
            else -> Unit
        }
    }
    val vector = when (hero) {
        DialogHero.DELETE -> Icons.Rounded.DeleteOutline
        DialogHero.DEVICES -> Icons.Rounded.Devices
        DialogHero.FINISH -> Icons.Rounded.Flag
        DialogHero.COPY -> Icons.Rounded.ContentCopy
        DialogHero.LANGUAGE -> Icons.Rounded.Language
        DialogHero.EDIT -> Icons.Rounded.Edit
        DialogHero.SIGN_OUT -> {
            LogoutIcon(icon) { 3f * pulse(progress.value) }
            return
        }
    }
    val colors = MaterialTheme.colorScheme
    Icon(
        imageVector = vector,
        contentDescription = null,
        tint = if (hero.destructive) colors.error else colors.primary,
        modifier = icon.drawWithContent {
            val fraction = progress.value
            if (fraction == 1f) {
                drawContent()
            } else {
                when (hero) {
                    DialogHero.DELETE -> drawBin(pulse(fraction))
                    DialogHero.DEVICES -> drawDevices(pulse(fraction))
                    DialogHero.COPY -> drawSheets(FastOutSlowInEasing.transform(fraction))
                    else -> drawContent()
                }
            }
        }
    )
}

private fun pulse(fraction: Float): Float {
    val peak = 0.44f
    val phase = if (fraction < peak) fraction / peak else (1f - fraction) / (1f - peak)
    return FastOutSlowInEasing.transform(phase)
}

// The cuts follow the gaps in the rounded Material icons' 24 × 24 viewport.
private fun ContentDrawScope.drawBin(lift: Float) {
    val unit = size.width / 24f
    clipRect(top = 6.5f * unit) { this@drawBin.drawContent() }
    translate(top = -1.5f * unit * lift) {
        rotate(-9f * lift, pivot = Offset(7f, 5f) * unit) {
            clipRect(bottom = 6.5f * unit) { this@drawBin.drawContent() }
        }
    }
}

private fun ContentDrawScope.drawDevices(separation: Float) {
    val unit = size.width / 24f
    val shift = 1.6f * unit * separation
    translate(left = -shift) {
        clipRect(left = 15f * unit, top = 7f * unit, clipOp = ClipOp.Difference) {
            this@drawDevices.drawContent()
        }
    }
    translate(left = shift) {
        clipRect(left = 15f * unit, top = 7f * unit) { this@drawDevices.drawContent() }
    }
}

private fun ContentDrawScope.drawSheets(separation: Float) {
    val unit = size.width / 24f
    val shift = 2f * unit * (1f - separation)
    translate(left = shift, top = -shift) {
        clipRect(left = 6f * unit, bottom = 19f * unit, clipOp = ClipOp.Difference) {
            this@drawSheets.drawContent()
        }
    }
    translate(left = -shift, top = shift) {
        clipRect(left = 6f * unit, bottom = 19f * unit) { this@drawSheets.drawContent() }
    }
}

@Preview(showBackground = true)
@Composable
private fun AnimatedDialogIconPreview() {
    SloukaTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DialogHero.entries.forEach { AnimatedDialogIcon(it) }
        }
    }
}
