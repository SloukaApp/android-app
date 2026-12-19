package com.slouka.app.ui.views.errors

import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import com.slouka.app.ui.theme.LocalDynamicAnimations

@Composable
internal fun ErrorRetryAction(
    seconds: Int,
    enabled: Boolean,
    onRetry: () -> Unit,
    deadlineMillis: Long? = null,
    durationMillis: Long = 0L
) {
    val animated = LocalDynamicAnimations.current
    val remaining = remember(deadlineMillis, durationMillis, animated) {
        mutableFloatStateOf(if (animated) remainingFraction(deadlineMillis, durationMillis) else 0f)
    }
    LaunchedEffect(remaining) {
        while (remaining.floatValue > 0f) {
            withFrameNanos { remaining.floatValue = remainingFraction(deadlineMillis, durationMillis) }
        }
    }

    val colors = MaterialTheme.colorScheme
    val fill = colors.errorContainer.copy(alpha = 0.24f)
    TextButton(
        onClick = onRetry,
        enabled = enabled && seconds == 0,
        colors = ButtonDefaults.textButtonColors(
            containerColor = colors.onErrorContainer,
            contentColor = colors.errorContainer,
            disabledContainerColor = colors.onErrorContainer.copy(alpha = 0.14f),
            disabledContentColor = colors.onErrorContainer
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
            if (seconds > 0) {
                Text(stringResource(R.string.network_retry_seconds, seconds))
            } else Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.network_retry))
        }
    }
}

private fun remainingFraction(deadlineMillis: Long?, durationMillis: Long): Float =
    if (deadlineMillis == null || durationMillis <= 0L) 0f else
    ((deadlineMillis - SystemClock.uptimeMillis()).toFloat() / durationMillis).coerceIn(0f, 1f)
