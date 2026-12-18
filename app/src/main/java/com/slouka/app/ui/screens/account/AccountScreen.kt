package com.slouka.app.ui.screens.account

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.R
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.navigation.AccountSectionRoute
import com.slouka.app.ui.navigation.PasswordChangeRoute
import com.slouka.app.ui.navigation.SessionsRoute
import com.slouka.app.ui.navigation.TimezoneRoute
import com.slouka.app.ui.screens.account.model.AccountViewModel
import com.slouka.app.ui.screens.account.model.AccountViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.settings.GroupedList
import com.slouka.app.ui.views.settings.GroupedListDefaults

@Composable
fun AccountScreenRoot(
    onBack: () -> Unit,
    onSessionsClick: () -> Unit,
    onPasswordChangeClick: () -> Unit,
    onTimezoneClick: () -> Unit,
    selectedSection: AccountSectionRoute? = null,
    settingModifier: (route: AccountSectionRoute, shape: RoundedCornerShape) -> Modifier = { _, _ -> Modifier },
    isInteractive: Boolean = true,
    viewModel: AccountViewModel = hiltViewModel()
) {
    val email by viewModel.accountEmail.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    AccountScreen(
        email = state.details?.email ?: email,
        state = state,
        onToggle = viewModel::toggleDetails,
        onRetry = viewModel::loadDetails,
        onBack = onBack,
        onSessionsClick = onSessionsClick,
        onPasswordChangeClick = onPasswordChangeClick,
        onTimezoneClick = onTimezoneClick,
        selectedSection = selectedSection,
        settingModifier = settingModifier,
        isInteractive = isInteractive
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountScreen(
    email: String?,
    onBack: () -> Unit,
    onSessionsClick: () -> Unit,
    onPasswordChangeClick: () -> Unit,
    onTimezoneClick: () -> Unit,
    selectedSection: AccountSectionRoute? = null,
    settingModifier: (route: AccountSectionRoute, shape: RoundedCornerShape) -> Modifier = { _, _ -> Modifier },
    isInteractive: Boolean = true,
    state: AccountViewState = AccountViewState(),
    onToggle: () -> Unit = {},
    onRetry: () -> Unit = {}
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.account_menu_manage)) },
            navigationIcon = {
                IconButton(onClick = onBack, enabled = isInteractive) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
                }
            }
        )
    }) { innerPadding ->
        Column(
            Modifier
                .padding(innerPadding)
                .centeredWidth()
                .verticalScroll(rememberScrollState(), enabled = isInteractive)
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            GroupedList(count = 1, modifier = Modifier.padding(bottom = 16.dp)) {
                AccountDetailsItem(email, state, isInteractive, onToggle, onRetry)
            }
            GroupedList(
                count = 1,
                title = stringResource(R.string.account_profile),
                modifier = Modifier.padding(bottom = 16.dp),
                itemModifier = { settingModifier(TimezoneRoute, GroupedListDefaults.itemShape(it, 1)) }
            ) {
                AccountSettingItem(
                    title = stringResource(R.string.timezone_title),
                    icon = Icons.Rounded.Schedule,
                    enabled = isInteractive,
                    selected = selectedSection?.let { it == TimezoneRoute },
                    onClick = onTimezoneClick
                )
            }
            val settings = listOf(PasswordChangeRoute, SessionsRoute)
            GroupedList(
                count = settings.size,
                title = stringResource(R.string.account_security),
                itemModifier = { index ->
                    settingModifier(settings[index], GroupedListDefaults.itemShape(index, settings.size))
                }
            ) { index ->
                val isPasswordItem = settings[index] == PasswordChangeRoute
                val title = if (isPasswordItem) R.string.password_change_title else R.string.account_sessions
                val icon = if (isPasswordItem) Icons.Rounded.Lock else Icons.Rounded.Devices
                AccountSettingItem(
                    title = stringResource(title),
                    icon = icon,
                    enabled = isInteractive,
                    selected = selectedSection?.let { it == settings[index] },
                    onClick = if (isPasswordItem) onPasswordChangeClick else onSessionsClick
                )
            }
        }
    }
}

@Composable
private fun AccountSettingItem(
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

@Preview(showBackground = true)
@Composable
private fun AccountScreenPreview() {
    SloukaTheme {
        AccountScreen(
            email = stringResource(R.string.preview_account_email),
            onBack = {},
            onSessionsClick = {},
            onPasswordChangeClick = {},
            onTimezoneClick = {}
        )
    }
}
