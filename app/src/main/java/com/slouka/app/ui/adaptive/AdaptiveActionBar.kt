package com.slouka.app.ui.adaptive

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun AdaptiveActionBar(
    floating: Boolean,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 456.dp,
    panelPadding: PaddingValues = PaddingValues(8.dp),
    compactPadding: PaddingValues = PaddingValues(16.dp),
    compactColor: Color = Color.Transparent,
    content: @Composable (buttonModifier: Modifier) -> Unit
) {
    if (floating) {
        val colors = MaterialTheme.colorScheme
        val fade = Brush.verticalGradient(
            0f to colors.background.copy(alpha = 0f),
            0.6f to colors.background.copy(alpha = 0.86f),
            1f to colors.background
        )
        Surface(
            modifier = modifier
                .background(fade)
                .bottomActionInsets()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .centeredWidth(maxWidth),
            shape = RoundedCornerShape(32.dp),
            color = colors.surfaceContainerHighest,
            shadowElevation = 6.dp
        ) {
            Box(Modifier.padding(panelPadding)) {
                // Fill the Material touch target so only the panel padding surrounds the button.
                content(Modifier.heightIn(min = 48.dp))
            }
        }
    } else {
        Box(modifier.fillMaxWidth().background(compactColor).bottomActionInsets().padding(compactPadding)) {
            content(Modifier)
        }
    }
}

// Floating controls overlap the viewport. Reserve their height at the end of the scrollable content.
@Composable
internal fun Modifier.actionViewport(padding: PaddingValues, floating: Boolean): Modifier =
    if (floating) {
        this.padding(top = padding.calculateTopPadding())
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    } else this.padding(padding)

internal fun PaddingValues.actionSpace(floating: Boolean): Dp =
    if (floating) this.calculateBottomPadding() else 0.dp
