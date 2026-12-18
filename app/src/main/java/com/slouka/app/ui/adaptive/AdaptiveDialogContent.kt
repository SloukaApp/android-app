package com.slouka.app.ui.adaptive

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.animations.revealContainer

@Composable
internal fun AdaptiveDialogContent(
    maxWidth: Dp,
    maxHeight: Dp,
    progress: () -> Float,
    anchor: (() -> Rect?)?,
    shape: RoundedCornerShape,
    container: Color,
    modifier: Modifier = Modifier,
    containerAlpha: (Float) -> Float = { 1f },
    imeReady: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val floating = currentAppWindowInfo().useFloatingDialogs
    val colors = MaterialTheme.colorScheme
    val scrim = colors.scrim
    val radius = if (floating) 28.dp else 0.dp
    val reveal = if (anchor == null) {
        Modifier.graphicsLayer { alpha = progress() }.clip(RoundedCornerShape(radius)).background(colors.background)
    } else {
        Modifier.revealContainer(
            anchor = anchor,
            shape = shape,
            container = container,
            background = colors.background,
            progress = progress,
            containerAlpha = containerAlpha,
            targetRadius = radius
        )
    }
    val frame = if (floating) {
        val insets = if (imeReady) WindowInsets.safeDrawing else WindowInsets.systemBars
        Modifier.drawBehind { drawRect(scrim, alpha = 0.48f * progress()) }
            .windowInsetsPadding(insets)
            .padding(24.dp)
    } else Modifier
    val panel = if (floating) Modifier.sizeIn(maxWidth = maxWidth, maxHeight = maxHeight) else Modifier
    Box(Modifier.fillMaxSize().then(frame), contentAlignment = Alignment.Center) {
        Box(
            modifier = panel.fillMaxSize().then(modifier).then(reveal),
            content = content
        )
    }
}
