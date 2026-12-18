package com.slouka.app.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.R
import com.slouka.app.notifications.ReminderSettings
import com.slouka.app.settings.AppLanguage
import com.slouka.app.settings.AppSettings
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.hints.LocalHints
import com.slouka.app.ui.onboarding.LocalOnboarding
import com.slouka.app.ui.screens.settings.model.AppSettingsViewModel
import com.slouka.app.ui.screens.settings.model.ReminderViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.decos.AnimatedFlame
import com.slouka.app.ui.views.decos.FlameMode
import com.slouka.app.ui.views.settings.GroupedList
import com.slouka.app.ui.views.settings.GroupedListDefaults
import com.slouka.app.ui.views.settings.LanguageSettings
import com.slouka.app.ui.views.settings.NotificationSettings

@Composable
fun AppSettingsScreenRoot(
    onAbout: () -> Unit,
    onBack: () -> Unit,
    viewModel: AppSettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val reminder by viewModel.reminderState.collectAsStateWithLifecycle()
    AppSettingsScreen(
        settings = settings,
        notificationSettings = {
            NotificationSettings(
                state = reminder,
                onEnabled = viewModel::setRemindersEnabled,
                onTimeChange = viewModel::syncReminder,
                onPermissionChanged = viewModel::refreshPermission,
                onRetry = { viewModel.syncReminder() }
            )
        },
        onBack = onBack,
        onAbout = onAbout,
        onLanguageChange = viewModel::setLanguage,
        onDynamicFlameChange = viewModel::setDynamicFlameEnabled,
        onFlameTransitionsChange = viewModel::setAnimateFlameChanges
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppSettingsScreen(
    settings: AppSettings,
    notificationSettings: @Composable () -> Unit,
    onAbout: () -> Unit,
    onBack: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onDynamicFlameChange: (Boolean) -> Unit,
    onFlameTransitionsChange: (Boolean) -> Unit
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.app_settings_title)) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
                }
            }
        )
    }) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .centeredWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            LanguageSettings(settings.language, onLanguageChange)
            notificationSettings()
            FlameSettingsGroup(settings, onDynamicFlameChange, onFlameTransitionsChange)
            LocalOnboarding.current?.let { tour ->
                val hints = LocalHints.current ?: return@let
                val state by hints.state.collectAsStateWithLifecycle()
                GroupedList(count = 3) { index ->
                    when (index) {
                        0 -> ListItem(
                            headlineContent = { Text(stringResource(R.string.tour_replay)) },
                            leadingContent = { Icon(Icons.Rounded.School, contentDescription = null) },
                            colors = GroupedListDefaults.itemColors(),
                            modifier = Modifier.clickable(onClick = tour.replay)
                        )
                        1 -> ListItem(
                            headlineContent = { Text(stringResource(R.string.hints_enabled)) },
                            leadingContent = { Icon(Icons.Rounded.Lightbulb, contentDescription = null) },
                            trailingContent = { Switch(checked = state.enabled, onCheckedChange = null) },
                            colors = GroupedListDefaults.itemColors(),
                            modifier = Modifier.toggleable(state.enabled, role = Role.Switch, onValueChange = hints::setEnabled)
                        )
                        else -> ListItem(
                            headlineContent = { Text(stringResource(R.string.hints_reset)) },
                            leadingContent = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
                            colors = GroupedListDefaults.itemColors(),
                            modifier = Modifier.clickable(enabled = state.seen.isNotEmpty(), onClick = hints::reset)
                        )
                    }
                }
            }
            GroupedList(count = 1) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.about_title)) },
                    leadingContent = { Icon(Icons.Rounded.Info, contentDescription = null) },
                    colors = GroupedListDefaults.itemColors(),
                    modifier = Modifier.clickable(onClick = onAbout)
                )
            }
        }
    }
}

@Composable
private fun FlameSettingsGroup(
    settings: AppSettings,
    onDynamicFlameChange: (Boolean) -> Unit,
    onFlameTransitionsChange: (Boolean) -> Unit
) {
    GroupedList(count = 2, title = stringResource(R.string.app_settings_flame)) { index ->
        when (index) {
            0 -> ListItem(
                headlineContent = { Text(stringResource(R.string.app_settings_flame_dynamic)) },
                leadingContent = {
                    AnimatedFlame(
                        mode = if (settings.dynamicFlameEnabled) FlameMode.BURNING else FlameMode.BURNING_STATIC,
                        modifier = Modifier.size(28.dp),
                        animateStateChanges = settings.animateFlameChanges
                    )
                },
                trailingContent = { Switch(checked = settings.dynamicFlameEnabled, onCheckedChange = null) },
                colors = GroupedListDefaults.itemColors(),
                modifier = Modifier.toggleable(
                    value = settings.dynamicFlameEnabled,
                    role = Role.Switch,
                    onValueChange = onDynamicFlameChange
                )
            )
            else -> ListItem(
                headlineContent = { Text(stringResource(R.string.app_settings_flame_transitions)) },
                trailingContent = { Switch(checked = settings.animateFlameChanges, onCheckedChange = null) },
                colors = GroupedListDefaults.itemColors(),
                modifier = Modifier.toggleable(
                    value = settings.animateFlameChanges,
                    role = Role.Switch,
                    onValueChange = onFlameTransitionsChange
                )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppSettingsScreenPreview() {
    SloukaTheme {
        AppSettingsScreen(
            settings = AppSettings(),
            notificationSettings = {
                NotificationSettings(ReminderViewState(ReminderSettings(), allowed = true), {}, {}, {}, {})
            },
            onBack = {},
            onAbout = {},
            onLanguageChange = {},
            onDynamicFlameChange = {},
            onFlameTransitionsChange = {}
        )
    }
}
