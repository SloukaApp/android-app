package com.slouka.app.ui.views.errors

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.slouka.app.network.errors.NetworkError
import com.slouka.app.ui.errors.ErrorViewState

internal val ErrorViewState.icon: ImageVector
    get() = when (this.reason) {
        NetworkError.CONNECTION -> Icons.Rounded.WifiOff
        NetworkError.TIMEOUT -> Icons.Rounded.Timer
        NetworkError.RATE_LIMIT -> Icons.Rounded.HourglassTop
        NetworkError.SERVER -> Icons.Rounded.CloudOff
        NetworkError.NOT_FOUND -> Icons.Rounded.LinkOff
        NetworkError.UNAUTHORIZED, NetworkError.FORBIDDEN -> Icons.Rounded.Lock
        else -> Icons.Rounded.ErrorOutline
    }

@Composable
internal fun ErrorNotice(error: ErrorViewState) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(16.dp),
        color = colors.errorContainer,
        contentColor = colors.onErrorContainer
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(error.icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Text((error.description ?: error.title).resolve(), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
