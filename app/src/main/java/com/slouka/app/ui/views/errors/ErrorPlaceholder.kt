package com.slouka.app.ui.views.errors

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.network.errors.NetworkError
import com.slouka.app.ui.UiText
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.ui.theme.SloukaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun ErrorPlaceholder(
    error: ErrorViewState,
    enabled: Boolean = true,
    loading: Boolean = false,
    onRetry: (() -> Unit)? = null,
    seconds: Int = rememberRetrySeconds(error),
    compact: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visible,
        enter = fadeIn(tween(220)) + scaleIn(tween(320), initialScale = 0.92f)
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp).padding(vertical = 12.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (compact) {
                Icon(error.icon, contentDescription = null, tint = colors.primary)
            } else {
                Box(
                    modifier = Modifier.size(108.dp).drawBehind {
                        val radius = size.minDimension / 2
                        drawCircle(colors.secondaryContainer, radius * 0.88f)
                        repeat(12) { index ->
                            val angle = index * PI / 6
                            val offset = Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (radius * 0.72f)
                            drawCircle(colors.secondaryContainer, radius * 0.28f, center + offset)
                        }
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(error.icon, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(56.dp))
                }
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text = error.title.resolve(),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                textAlign = TextAlign.Center,
                style = if (compact) typography.titleSmall else typography.titleLarge
            )
            error.description?.let {
                Text(it.resolve(), textAlign = TextAlign.Center, style = typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            if (onRetry != null) RetryButton(seconds, enabled, loading, onRetry)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ErrorPlaceholderPreview() {
    SloukaTheme {
        ErrorPlaceholder(
            error = ErrorViewState(UiText.Resource(R.string.decks_error_load), UiText.Resource(R.string.network_server), NetworkError.SERVER),
            enabled = true,
            loading = false,
            onRetry = {}
        )
    }
}
