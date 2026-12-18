package com.slouka.app.ui.screens.about.parts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.theme.SloukaTheme

@Composable
internal fun AboutLogo(
    taps: Int,
    progress: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val fan by animateFloatAsState(taps / 6f, spring(0.6f, 460f), label = "logo_fan")
    val tilt = remember { Animatable(0f) }
    LaunchedEffect(taps) {
        if (taps == 5) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (taps != 0) tilt.snapTo(if (taps % 2 == 0) -9f else 9f)
        tilt.animateTo(0f, spring(0.5f, 340f))
    }
    Box(
        modifier.size(112.dp)
            .background(colorResource(R.color.ic_launcher_background), RoundedCornerShape(32.dp))
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Rounded.DeveloperMode, null, tint = Color.White,
            modifier = Modifier.size(46.dp).graphicsLayer { alpha = (progress() * 4f).coerceIn(0f, 1f) }
        )
        repeat(3) { index ->
            val direction = index - 1
            val entrance = remember { Animatable(if (index == 2) 1f else 0f) }
            LaunchedEffect(Unit) { entrance.animateTo(1f, tween(420, delayMillis = 100 + index * 90)) }
            val tint = when (index) {
                0 -> ColorFilter.tint(Color(0xFF1D398F))
                1 -> ColorFilter.tint(Color(0xFFBDDBFF))
                else -> null
            }
            Image(
                painterResource(R.drawable.ic_about_card),
                contentDescription = if (index == 2) stringResource(R.string.app_name) else null,
                colorFilter = tint,
                modifier = Modifier.size(44.dp, 60.dp).graphicsLayer {
                    val scatter = (progress() / 0.38f).coerceIn(0f, 1f)
                    val spread = entrance.value * (1f + 0.52f * fan)
                    translationX = direction * (14.dp.toPx() * spread + 100.dp.toPx() * scatter)
                    translationY = -direction * 4.dp.toPx() * spread +
                        (if (index == 1) 108.dp else (-65).dp).toPx() * scatter
                    rotationZ = -direction * (20f * spread + 42f * scatter) + tilt.value
                    alpha = 1f - scatter
                }
            )
        }
    }
}

@Preview
@Composable
private fun AboutLogoPreview() {
    SloukaTheme { AboutLogo(0, { 0f }, {}) }
}
