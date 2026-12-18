package com.slouka.app.ui.views.errors

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.errors.ErrorViewState

@Composable
internal fun ErrorBanner(
    error: ErrorViewState,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    action: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = colors.errorContainer, contentColor = colors.onErrorContainer) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 10.dp, end = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(error.icon, contentDescription = null, tint = colors.onErrorContainer)
            Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
                Text(error.title.resolve(), style = MaterialTheme.typography.titleSmall)
                val description = supportingText ?: error.description?.resolve()
                if (description != null) {
                    Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer.copy(alpha = 0.88f))
                }
            }
            action()
        }
    }
}

@Composable
internal fun RetryErrorBanner(
    error: ErrorViewState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    supportingText: String? = null
) {
    ErrorBanner(error, modifier, supportingText) {
        ErrorRetryAction(rememberRetrySeconds(error), enabled, onRetry)
    }
}
