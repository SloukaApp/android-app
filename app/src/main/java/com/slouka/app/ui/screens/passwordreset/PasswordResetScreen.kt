package com.slouka.app.ui.screens.passwordreset

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.slouka.app.R
import com.slouka.app.ui.animations.PasswordResetTransitionMillis
import com.slouka.app.ui.animations.passwordResetBounds
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetPhase
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewEffect
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewEvent
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewModel
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewStep
import com.slouka.app.ui.screens.passwordreset.parts.PasswordResetCodePart
import com.slouka.app.ui.screens.passwordreset.parts.PasswordResetEmailPart
import com.slouka.app.ui.views.bars.ProgressTopAppBar
import com.slouka.app.ui.views.forms.AuthScaffold
import com.slouka.app.ui.views.snackbars.SlidingSnackbarHost
import com.slouka.app.ui.views.forms.authFormAlignment
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SharedTransitionScope.PasswordResetScreen(
    initialEmail: String,
    visibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onPasswordReset: (String) -> Unit,
    viewModel: PasswordResetViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = rememberPasswordResetSnackbar(viewModel)
    val autofill = LocalAutofillManager.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val isCodeStep = state.step == PasswordResetViewStep.CODE
    val codeRequested = state.phase == PasswordResetPhase.CODE_READY || isCodeStep
    val visible = visibilityScope.transition.targetState == EnterExitState.Visible
    val backgroundIcons = remember { listOf(Icons.Rounded.Email, Icons.Rounded.LockReset, Icons.Rounded.Key) }
    var progressIsIndeterminate by remember { mutableStateOf(state.isLoading) }
    val onEvent = viewModel::onEvent
    val changeEmail = {
        focus.clearFocus()
        keyboard?.hide()
        autofill?.cancel()
        onEvent(PasswordResetViewEvent.ChangeEmail)
    }
    val goBack = if (isCodeStep) changeEmail else onBack

    LaunchedEffect(viewModel, initialEmail) {
        viewModel.initializeEmail(initialEmail)
    }

    BackHandler(enabled = !state.canEdit || isCodeStep) {
        if (state.canEdit) goBack()
    }

    AuthScaffold(
        modifier = Modifier.fillMaxSize()
            .then(passwordResetBounds(visibilityScope)),
        header = { headerModifier, scrollBehavior ->
            ProgressTopAppBar(
                modifier = headerModifier,
                paneDescription = if (isCodeStep) stringResource(R.string.verification_enter_code_for_email, state.email)
                else stringResource(R.string.password_reset_request_description),
                title = stringResource(
                    if (isCodeStep) R.string.password_reset_code_title else R.string.password_reset_request_title
                ),
                steps = intArrayOf(
                    if (codeRequested) 100 else -1,
                    when (state.phase) {
                        PasswordResetPhase.RESET -> 100
                        PasswordResetPhase.RESENDING_CODE, PasswordResetPhase.RESETTING -> -1
                        else -> 0
                    }
                ),
                scrollBehavior = scrollBehavior,
                showProgress = state.isLoading || codeRequested,
                backgroundIcons = backgroundIcons,
                backgroundEnterDelayMillis = PasswordResetTransitionMillis.toLong(),
                visibilityScope = visibilityScope,
                sharedTransitionScope = this,
                onProgressIndeterminateChanged = { progressIsIndeterminate = it },
                navigationIcon = {
                    IconButton(enabled = state.canEdit, onClick = goBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
                    }
                }
            )
        },
        snackbarHost = { SlidingSnackbarHost(snackbarHostState) }
    ) { padding, _ ->
        AnimatedContent(
            targetState = state.step,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .clipToBounds(),
            transitionSpec = {
                val direction = if (targetState == PasswordResetViewStep.CODE) 1 else -1
                val enter = slideInHorizontally(tween(PasswordResetTransitionMillis)) { it * direction } + fadeIn()
                val exit = slideOutHorizontally(tween(PasswordResetTransitionMillis)) { -it * direction } + fadeOut()
                (enter togetherWith exit).using(null)
            },
            label = "password_reset_steps"
        ) { step ->
            Column(
                modifier = Modifier.fillMaxSize()
                    .authFormAlignment()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (step) {
                        PasswordResetViewStep.EMAIL -> PasswordResetEmailPart(
                            state = state,
                            visible = visible && state.step == step,
                            progressIsIndeterminate = progressIsIndeterminate,
                            onEvent = onEvent
                        )
                        PasswordResetViewStep.CODE -> PasswordResetCodePart(
                            state = state,
                            visible = visible && state.step == step,
                            progressIsIndeterminate = progressIsIndeterminate,
                            onEvent = onEvent,
                            onChangeEmail = changeEmail,
                            onPasswordReset = onPasswordReset
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberPasswordResetSnackbar(viewModel: PasswordResetViewModel): SnackbarHostState {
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
