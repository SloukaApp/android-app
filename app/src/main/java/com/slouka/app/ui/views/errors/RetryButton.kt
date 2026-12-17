package com.slouka.app.ui.views.errors

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.errors.ErrorViewState
import kotlinx.coroutines.delay

@Composable
internal fun rememberRetrySeconds(error: ErrorViewState?): Int {
    val deadline = error?.retryAtMillis ?: return 0
    var seconds by remember(deadline) { mutableIntStateOf(error.remainingSeconds()) }
    LaunchedEffect(deadline) {
        while (seconds > 0) {
            delay(1_000L)
            seconds = error.remainingSeconds()
        }
    }
    return seconds
}

@Composable
internal fun retryLabel(@StringRes action: Int, seconds: Int): String =
    if (seconds > 0) stringResource(R.string.network_retry_in, seconds) else stringResource(action)

@Composable
internal fun RetryButton(seconds: Int, enabled: Boolean, loading: Boolean, onRetry: () -> Unit) {
    FilledTonalButton(
        onClick = onRetry,
        enabled = enabled && !loading && seconds == 0,
        colors = ButtonDefaults.filledTonalButtonColors(disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant)
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(ButtonDefaults.IconSize), strokeWidth = 2.dp)
        } else {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        }
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(retryLabel(R.string.network_retry, seconds))
    }
}
