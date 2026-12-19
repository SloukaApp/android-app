package com.slouka.app.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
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
import com.slouka.app.ui.navigation.AboutRoute
import com.slouka.app.ui.navigation.AnimationSettingsRoute
import com.slouka.app.ui.navigation.AppSettingsSectionRoute
import com.slouka.app.ui.navigation.GeneralSettingsRoute
import com.slouka.app.ui.navigation.TipsSettingsRoute
import com.slouka.app.ui.onboarding.LocalOnboarding
import com.slouka.app.ui.screens.settings.model.AppSettingsViewModel
import com.slouka.app.ui.screens.settings.model.ReminderViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.settings.AnimationSettings
import com.slouka.app.ui.views.settings.GroupedList
import com.slouka.app.ui.views.settings.GroupedListDefaults
import com.slouka.app.ui.views.settings.LanguageSettings
import com.slouka.app.ui.views.settings.NotificationSettings
import com.slouka.app.ui.views.settings.SettingsNavigationItem

@Composable
internal fun AppSettingsScreenRoot(
    onBack: (() -> Unit)?,
    section: AppSettingsSectionRoute? = null,
    onAbout: () -> Unit = {},
    aboutModifier: Modifier = Modifier,
    viewModel: AppSettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val reminder by viewModel.reminderState.collectAsStateWithLifecycle()
    AppSettingsScreen(
        settings = settings,
        section = section,
        aboutModifier = aboutModifier,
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
        onAnimationsChange = viewModel::setAnimationsEnabled,
        onDynamicFlameChange = viewModel::setDynamicFlameEnabled,
        onFlameTransitionsChange = viewModel::setAnimateFlameChanges
    )
}

@Composable
private fun AppSettingsScreen(
    settings: AppSettings,
    notificationSettings: @Composable () -> Unit,
    onAbout: () -> Unit,
    onBack: (() -> Unit)?,
    onLanguageChange: (AppLanguage) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onDynamicFlameChange: (Boolean) -> Unit,
    onFlameTransitionsChange: (Boolean) -> Unit,
    section: AppSettingsSectionRoute? = null,
    aboutModifier: Modifier = Modifier
) {
    AppSettingsLayout(section?.title ?: R.string.app_settings_title, onBack) {
        if (section == null || section == GeneralSettingsRoute) {
            LanguageSettings(settings.language, onLanguageChange)
            notificationSettings()
        }
        if (section == null || section == AnimationSettingsRoute) {
            AnimationSettings(
                settings, onAnimationsChange, onDynamicFlameChange, onFlameTransitionsChange,
                showTitle = section == null
            )
        }
        if (section == null || section == TipsSettingsRoute) TipSettings()
        if (section == null) {
            GroupedList(count = 1, modifier = aboutModifier) {
                SettingsNavigationItem(
                    title = stringResource(R.string.about_title),
                    icon = Icons.Rounded.Info,
                    enabled = true,
                    selected = null,
                    onClick = onAbout
                )
            }
        }
    }
}

private val AppSettingsSectionRoute.title: Int
    get() = when (this) {
        GeneralSettingsRoute -> R.string.app_settings_general
        AnimationSettingsRoute -> R.string.app_settings_animations
        TipsSettingsRoute -> R.string.app_settings_tips
        AboutRoute -> R.string.about_title
    }

@Composable
internal fun AppSettingsSections(
    selected: AppSettingsSectionRoute,
    onBack: () -> Unit,
    onSelect: (AppSettingsSectionRoute) -> Unit,
    settingModifier: (AppSettingsSectionRoute, RoundedCornerShape) -> Modifier,
    enabled: Boolean
) {
    val sections = listOf(GeneralSettingsRoute, AnimationSettingsRoute, TipsSettingsRoute, AboutRoute)
    AppSettingsLayout(R.string.app_settings_title, onBack) {
        GroupedList(
            count = sections.size,
            itemModifier = { index -> settingModifier(sections[index], GroupedListDefaults.itemShape(index, sections.size)) }
        ) { index ->
            val section = sections[index]
            SettingsNavigationItem(
                title = stringResource(section.title),
                icon = when (section) {
                    GeneralSettingsRoute -> Icons.Rounded.Tune
                    AnimationSettingsRoute -> Icons.Rounded.Animation
                    TipsSettingsRoute -> Icons.Rounded.Lightbulb
                    AboutRoute -> Icons.Rounded.Info
                },
                enabled = enabled,
                selected = section == selected,
                onClick = { onSelect(section) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppSettingsLayout(
    title: Int,
    onBack: (() -> Unit)?,
    content: @Composable () -> Unit
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(title)) },
            navigationIcon = {
                if (onBack != null) IconButton(onClick = onBack) {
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
            content()
        }
    }
}

@Composable
private fun TipSettings() {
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
}

@Preview(showBackground = true, widthDp = 320)
@Composable
private fun AppSettingsSectionsPreview() {
    SloukaTheme {
        AppSettingsSections(GeneralSettingsRoute, {}, {}, { _, _ -> Modifier }, enabled = true)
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
            onAnimationsChange = {},
            onDynamicFlameChange = {},
            onFlameTransitionsChange = {}
        )
    }
}
