package com.slouka.app.ui.screens.sessions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.slouka.app.R
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.hints.FeatureHint
import com.slouka.app.ui.hints.InlineHint
import com.slouka.app.ui.screens.account.AccountNavigationGuard
import com.slouka.app.ui.screens.sessions.model.SessionsViewEffect
import com.slouka.app.ui.screens.sessions.model.SessionsViewEvent
import com.slouka.app.ui.screens.sessions.model.SessionsViewModel
import com.slouka.app.ui.screens.sessions.model.SessionsViewState
import com.slouka.app.ui.views.dialogs.SignOutConfirmationDialog
import com.slouka.app.ui.views.errors.ErrorPlaceholder
import com.slouka.app.ui.views.settings.GroupedListDefaults
import com.slouka.app.ui.views.snackbars.SlidingSnackbarHost
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionsScreen(state: SessionsViewState, event: (SessionsViewEvent) -> Unit, onBack: (() -> Unit)?,
                   snackbarHostState: SnackbarHostState) {
    val (currentSessions, otherSessions) = remember(state.sessions) { state.sessions.partition { it.isCurrent } }
    var positioned by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.onGloballyPositioned { positioned = true },
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.account_sessions)) }, navigationIcon = {
                if (onBack != null) IconButton(onClick = onBack, enabled = !state.isSigningOutAll) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
                }
            })
        },
        snackbarHost = { SlidingSnackbarHost(snackbarHostState) }
    ) { padding ->
        val loadError = state.loadError
        val contentModifier = Modifier.fillMaxSize().padding(padding).centeredWidth()
        if (state.isLoading) {
            Box(contentModifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (loadError != null) {
            Box(contentModifier.verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                ErrorPlaceholder(
                    error = loadError,
                    enabled = !state.isSigningOutAll,
                    onRetry = { event(SessionsViewEvent.RetryLoading) }
                )
            }
        } else {
            LazyColumn(
                modifier = contentModifier,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(GroupedListDefaults.itemGap)
            ) {
                items(currentSessions, key = { it.id }) { session ->
                    Column(Modifier.padding(bottom = 16.dp - GroupedListDefaults.itemGap)) {
                        SessionCard(
                            session = session,
                            shape = GroupedListDefaults.itemShape(0, 1),
                            terminating = false,
                            expanded = state.expandedId == session.id,
                            onToggle = { event(SessionsViewEvent.ToggleDetails(session.id)) },
                            enabled = state.canSignOutAll,
                            onTerminate = {}
                        )
                        if (otherSessions.isNotEmpty()) {
                            InlineHint(
                                FeatureHint.SESSION_SWIPE,
                                Modifier.padding(top = 12.dp),
                                enabled = state.canSignOutAll && state.expandedId == null
                            )
                        }
                    }
                }
                itemsIndexed(otherSessions, key = { _, session -> session.id }) { index, session ->
                    Box(Modifier.animateItem()) {
                        SessionCard(
                            session = session,
                            shape = GroupedListDefaults.animatedItemShape(index, otherSessions.size),
                            terminating = session.id in state.terminatingIds,
                            expanded = state.expandedId == session.id,
                            onToggle = { event(SessionsViewEvent.ToggleDetails(session.id)) },
                            enabled = !state.isSigningOutAll && !state.isSignOutAllConfirmationOpen,
                            onTerminate = { event(SessionsViewEvent.TerminateSession(session.id)) }
                        )
                    }
                }
                if (otherSessions.isEmpty()) {
                    item { Text(stringResource(R.string.sessions_empty)) }
                }
                item {
                    SignOutAllDevicesCard(
                        enabled = state.canSignOutAll,
                        signingOut = state.isSigningOutAll,
                        onClick = { event(SessionsViewEvent.SignOutAllClicked) },
                        modifier = Modifier.padding(top = 24.dp - GroupedListDefaults.itemGap)
                    )
                }
            }
        }
    }
    if (positioned && state.isSignOutAllConfirmationOpen) {
        SignOutConfirmationDialog(
            allDevices = true,
            onDismiss = { event(SessionsViewEvent.SignOutAllDismissed) },
            onConfirm = { event(SessionsViewEvent.SignOutAllConfirmed) }
        )
    }
}

@Composable
fun SessionsScreenRoot(
    onBack: (() -> Unit)?,
    onNavigationBlocked: (Boolean) -> Unit = {},
    viewModel: SessionsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val hostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val resources = LocalResources.current
    LaunchedEffect(viewModel, lifecycleOwner, resources) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effect.collect { effect ->
                when (effect) {
                    is SessionsViewEffect.ShowError -> this@repeatOnLifecycle.launch {
                        hostState.showSnackbar(
                            effect.message.resolve(resources)
                        )
                    }
                }
            }
        }
    }
    AccountNavigationGuard(state.isSigningOutAll || state.terminatingIds.isNotEmpty(), onNavigationBlocked)
    SessionsScreen(state, viewModel::onEvent, onBack, hostState)
}
