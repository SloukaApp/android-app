package com.slouka.app.ui.views.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.settings.AppSettings
import com.slouka.app.ui.theme.LocalDynamicAnimations
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.decos.AnimatedFlame
import com.slouka.app.ui.views.decos.FlameMode

@Composable
internal fun AnimationSettings(
    settings: AppSettings,
    onAnimationsChange: (Boolean) -> Unit,
    onDynamicFlameChange: (Boolean) -> Unit,
    onFlameTransitionsChange: (Boolean) -> Unit,
    showTitle: Boolean = true
) {
    val enabled = settings.animationsEnabled && LocalDynamicAnimations.current
    GroupedList(count = 3, title = if (showTitle) stringResource(R.string.app_settings_animations) else null) { index ->
        when (index) {
            0 -> AnimationSwitch(
                title = stringResource(R.string.app_settings_animations_enabled),
                checked = settings.animationsEnabled,
                onChange = onAnimationsChange,
                description = stringResource(
                    if (settings.animationsEnabled && !enabled) R.string.app_settings_animations_system
                    else R.string.app_settings_animations_description
                )
            ) { Icon(Icons.Rounded.Animation, contentDescription = null) }
            1 -> AnimationSwitch(
                title = stringResource(R.string.app_settings_flame_dynamic),
                checked = settings.dynamicFlameEnabled,
                enabled = enabled,
                onChange = onDynamicFlameChange
            ) {
                AnimatedFlame(
                    mode = if (enabled && settings.dynamicFlameEnabled) FlameMode.BURNING else FlameMode.BURNING_STATIC,
                    modifier = Modifier.size(24.dp),
                    animateStateChanges = enabled && settings.animateFlameChanges
                )
            }
            else -> AnimationSwitch(
                title = stringResource(R.string.app_settings_flame_transitions),
                checked = settings.animateFlameChanges,
                enabled = enabled,
                onChange = onFlameTransitionsChange
            ) { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) }
        }
    }
}

@Composable
private fun AnimationSwitch(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    description: String? = null,
    icon: @Composable () -> Unit
) {
    ListItem(
        headlineContent = {
            Column(Modifier.padding(vertical = 4.dp)) {
                Text(title)
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        leadingContent = icon,
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        colors = GroupedListDefaults.itemColors(),
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.55f)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
    )
}

@Preview(showBackground = true)
@Composable
private fun AnimationSettingsPreview() {
    SloukaTheme { AnimationSettings(AppSettings(), {}, {}, {}) }
}
