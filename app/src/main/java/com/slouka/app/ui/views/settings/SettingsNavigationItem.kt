package com.slouka.app.ui.views.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
internal fun SettingsNavigationItem(
    title: String,
    icon: ImageVector,
    enabled: Boolean,
    selected: Boolean?,
    onClick: () -> Unit
) {
    val modifier = if (selected == null) {
        Modifier.clickable(enabled = enabled, onClick = onClick)
    } else {
        val color by animateColorAsState(
            if (selected) MaterialTheme.colorScheme.secondaryContainer else GroupedListDefaults.containerColor(),
            label = "account_section_color"
        )
        Modifier.background(color).selectable(selected = selected, enabled = enabled, onClick = onClick)
    }
    ListItem(
        headlineContent = { Text(title) },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = if (selected == null) {
            { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null) }
        } else null,
        colors = GroupedListDefaults.itemColors(),
        modifier = modifier
    )
}
