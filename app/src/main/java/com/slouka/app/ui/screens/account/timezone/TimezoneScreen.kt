package com.slouka.app.ui.screens.account.timezone

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.R
import com.slouka.app.ui.screens.account.timezone.model.TimezoneViewEvent
import com.slouka.app.ui.screens.account.timezone.model.TimezoneViewModel
import com.slouka.app.ui.screens.account.timezone.model.TimezoneViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.buttons.PrimaryButtonLabel
import com.slouka.app.ui.views.errors.ErrorNotice
import com.slouka.app.ui.views.errors.ErrorPlaceholder
import com.slouka.app.ui.views.errors.rememberRetrySeconds
import com.slouka.app.ui.views.errors.retryLabel
import com.slouka.app.ui.views.fadeScrollEdges
import com.slouka.app.ui.views.settings.GroupedListDefaults

@Composable
internal fun TimezoneScreenRoot(onBack: () -> Unit, viewModel: TimezoneViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    BackHandler(enabled = state.isSaving) {}
    TimezoneScreen(state, onBack, viewModel::onEvent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimezoneScreen(state: TimezoneViewState, onBack: () -> Unit, onEvent: (TimezoneViewEvent) -> Unit) {
    val seconds = rememberRetrySeconds(state.error)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.timezone_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !state.isSaving && !state.saved) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
                    }
                }
            )
        },
        bottomBar = {
            if (state.savedTimezone != null) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    Button(
                        onClick = { onEvent(TimezoneViewEvent.Save) },
                        enabled = state.canSave && seconds == 0,
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        val action = if (state.isSaving) R.string.timezone_saving else R.string.decks_save
                        PrimaryButtonLabel(retryLabel(action, seconds))
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.savedTimezone == null) {
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                    if (state.isLoading) CircularProgressIndicator()
                    state.error?.let { ErrorPlaceholder(it, onRetry = { onEvent(TimezoneViewEvent.Retry) }) }
                }
            } else {
                state.error?.let { ErrorNotice(it) }
                state.selection?.let { selection ->
                    Text(
                        stringResource(R.string.timezone_selected, selection.replace('_', ' ')),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                OutlinedTextField(
                    value = state.query,
                    onValueChange = { onEvent(TimezoneViewEvent.QueryChanged(it)) },
                    label = { Text(stringResource(R.string.timezone_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    enabled = !state.isSaving && !state.saved,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.query.isBlank()) {
                    state.deviceTimezone?.let { timezone ->
                        TextButton(
                            onClick = { onEvent(TimezoneViewEvent.Selected(timezone)) },
                            enabled = !state.isSaving && !state.saved
                        ) {
                            Text(stringResource(R.string.timezone_use_device, timezone.replace('_', ' ')))
                        }
                    }
                }
                if (state.timezones.isEmpty()) Text(stringResource(R.string.timezone_no_results))
                val list = rememberLazyListState()
                LazyColumn(
                    modifier = Modifier.weight(1f).selectableGroup().fadeScrollEdges(list, MaterialTheme.colorScheme.background),
                    state = list,
                    verticalArrangement = Arrangement.spacedBy(GroupedListDefaults.itemGap),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    itemsIndexed(state.timezones, key = { _, timezone -> timezone }) { index, timezone ->
                        val selected = timezone == state.selection
                        Surface(
                            shape = GroupedListDefaults.animatedItemShape(index, state.timezones.size),
                            color = GroupedListDefaults.containerColor()
                        ) {
                            ListItem(
                                modifier = Modifier.selectable(
                                    selected = selected,
                                    enabled = !state.isSaving && !state.saved,
                                    role = Role.RadioButton,
                                    onClick = { onEvent(TimezoneViewEvent.Selected(timezone)) }
                                ),
                                headlineContent = { Text(timezone.replace('_', ' ')) },
                                trailingContent = { RadioButton(selected, onClick = null) },
                                colors = GroupedListDefaults.itemColors()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TimezoneScreenPreview() {
    SloukaTheme {
        TimezoneScreen(
            state = TimezoneViewState(
                savedTimezone = "UTC",
                selection = "Europe/Minsk",
                deviceTimezone = "Europe/Minsk",
                timezones = listOf("Europe/Minsk", "Europe/Vilnius", "Europe/Warsaw", "UTC"),
                isLoading = false
            ),
            onBack = {},
            onEvent = {}
        )
    }
}
