package com.slouka.app.ui.screens.home.parts

import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.screens.home.model.DeckRefreshErrorDurationMillis

@Composable
internal fun DeckRefreshRetryButton(deadlineMillis: Long, enabled: Boolean, onRetry: () -> Unit) {
    val remaining = remember(deadlineMillis) { mutableFloatStateOf(remainingFraction(deadlineMillis)) }
    LaunchedEffect(deadlineMillis) {
        while (remaining.floatValue > 0f) {
            withFrameNanos { remaining.floatValue = remainingFraction(deadlineMillis) }
        }
    }

    val colors = MaterialTheme.colorScheme
    val fill = colors.primary.copy(alpha = 0.22f)
    TextButton(
        onClick = onRetry,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            containerColor = colors.surfaceContainerHigh,
            contentColor = colors.onSurface,
            disabledContainerColor = colors.surfaceContainerHigh
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = ButtonDefaults.MinWidth, minHeight = ButtonDefaults.MinHeight)
                .drawBehind {
                    val width = size.width * remaining.floatValue
                    val start = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                    drawRect(fill, topLeft = Offset(start, 0f), size = Size(width, size.height))
                }
                .padding(ButtonDefaults.TextButtonContentPadding),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(R.string.decks_retry))
        }
    }
}

private fun remainingFraction(deadlineMillis: Long): Float =
    ((deadlineMillis - SystemClock.uptimeMillis()).toFloat() / DeckRefreshErrorDurationMillis).coerceIn(0f, 1f)
