package com.slouka.app.ui.views.settings

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.slouka.app.R
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Instant

@Composable
internal fun ExpandableDetails(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    expanded: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    headerModifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
    details: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, tween(220), label = "details_arrow")
    Column(Modifier.fillMaxWidth().animateContentSize(tween(220))) {
        Row(
            modifier = headerModifier.fillMaxWidth().clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = stringResource(if (expanded) R.string.details_hide else R.string.details_show),
                onClick = onToggle
            ).heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium,
                        maxLines = if (expanded) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        Icons.Rounded.KeyboardArrowDown, contentDescription = null,
                        modifier = Modifier.size(20.dp).rotate(rotation), tint = colors.onSurfaceVariant
                    )
                }
                if (subtitle != null) Text(
                    subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis
                )
            }
            action?.invoke()
        }
        if (expanded) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(color = colors.outlineVariant)
                details()
            }
        }
    }
}

@Composable
internal fun DetailValue(@StringRes label: Int, value: String, selectable: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        val text = @Composable { Text(value, style = MaterialTheme.typography.bodyMedium) }
        if (selectable) SelectionContainer { text() } else text()
    }
}

@Composable
internal fun localDateTime(instant: Instant): String {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    return remember(instant, locale) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
            .format(Date(instant.toEpochMilliseconds()))
    }
}
