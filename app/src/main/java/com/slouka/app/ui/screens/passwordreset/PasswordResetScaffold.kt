package com.slouka.app.ui.screens.passwordreset

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.slouka.app.R
import com.slouka.app.ui.animations.PasswordResetTransitionMillis
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewEffect
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewModel
import com.slouka.app.ui.views.bars.ProgressTopAppBar
import com.slouka.app.ui.views.snackbars.SlidingSnackbarHost
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SharedTransitionScope.PasswordResetScaffold(
    title: String,
    isLoading: Boolean,
    canGoBack: Boolean,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    visibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(progressIsIndeterminate: Boolean) -> Unit
) {
    val steps = remember { intArrayOf(-1) }
    val backgroundIcons = remember { listOf(Icons.Rounded.Email, Icons.Rounded.LockReset, Icons.Rounded.Key) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    var progressIsIndeterminate by remember { mutableStateOf(isLoading) }

    BackHandler(enabled = !canGoBack) {}

    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ProgressTopAppBar(
                title = title,
                steps = steps,
                scrollBehavior = scrollBehavior,
                showProgress = isLoading,
                backgroundIcons = backgroundIcons,
                backgroundEnterDelayMillis = PasswordResetTransitionMillis.toLong(),
                visibilityScope = visibilityScope,
                sharedTransitionScope = this,
                onProgressIndeterminateChanged = { progressIsIndeterminate = it },
                navigationIcon = {
                    IconButton(enabled = canGoBack, onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
                    }
                }
            )
        },
        snackbarHost = { SlidingSnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                content(progressIsIndeterminate)
            }
        }
    }
}

@Composable
internal fun rememberPasswordResetSnackbar(viewModel: PasswordResetViewModel): SnackbarHostState {
    val hostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val resources = LocalResources.current
    LaunchedEffect(viewModel.effect, lifecycleOwner, resources) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.effect.collect { effect ->
                when (effect) {
                    is PasswordResetViewEffect.ShowError -> launch { hostState.showSnackbar(effect.message.resolve(resources)) }
                }
            }
        }
    }
    return hostState
}
