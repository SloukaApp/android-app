package com.slouka.app.ui.screens.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.slouka.app.R
import com.slouka.app.account.validation.FormField
import com.slouka.app.ui.animations.authPanel
import com.slouka.app.ui.animations.authPanelProgress
import com.slouka.app.ui.animations.passwordResetBounds
import com.slouka.app.ui.animations.rememberInvalidInputFeedback
import com.slouka.app.ui.screens.login.model.LoginViewEffect
import com.slouka.app.ui.screens.login.model.LoginViewEvent
import com.slouka.app.ui.screens.login.model.LoginViewModel
import com.slouka.app.ui.screens.login.model.LoginViewState
import com.slouka.app.ui.screens.login.parts.LoginClubCard
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.bars.ProgressTopAppBar
import com.slouka.app.ui.views.buttons.AnimatedBottomButton
import com.slouka.app.ui.views.decos.memberAvatarSharedElement
import com.slouka.app.ui.views.dividers.TextDivider
import com.slouka.app.ui.views.fields.PasswordField
import com.slouka.app.ui.views.forms.AuthFormLayout
import com.slouka.app.ui.views.snackbars.SlidingSnackbarHost
import com.slouka.app.ui.views.snackbars.SuccessSnackbarVisuals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedTransitionScope.LoginScreen(
    state: LoginViewState,
    event: (LoginViewEvent) -> Unit,
    onRegisterClick: () -> Unit,
    visibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier,
    onForgotPassword: (String) -> Unit = {},
    onHomeShortcut: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    closePanelsOnEnter: Boolean = false
) {
    val focusManager = LocalFocusManager.current
    val autofillManager = LocalAutofillManager.current
    val feedback = Modifier.rememberInvalidInputFeedback(state.invalidAttempt)
    val canEdit = !state.isLoading && !state.isLoginSuccessful
    val emailError = state.fieldErrors[FormField.EMAIL]
    val emailFeedback = if (FormField.EMAIL in state.shakenFields) feedback else Modifier
    val passwordFeedback = if (FormField.PASSWORD in state.shakenFields) feedback else Modifier
    val skipIntro = rememberSaveable { closePanelsOnEnter }
    val closingPanels = closePanelsOnEnter && visibilityScope.transition.currentState == EnterExitState.PreEnter
    val panelProgress = visibilityScope.authPanelProgress(
        openOnExit = state.isLoginSuccessful,
        closeOnEnter = closePanelsOnEnter
    )
    var clubCardVisibility by rememberSaveable { mutableStateOf(skipIntro) }
    var loginButtonVisibility by rememberSaveable { mutableStateOf(skipIntro) }
    var showTopBarBackground by rememberSaveable { mutableStateOf(skipIntro) }
    var progressIsIndeterminate by remember { mutableStateOf(state.isLoading) }
    var autofillCommitted by rememberSaveable { mutableStateOf(false) }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    LaunchedEffect(state.isLoginSuccessful, autofillManager) {
        if (state.isLoginSuccessful && !autofillCommitted) {
            autofillManager?.commit()
            autofillCommitted = true
        }
    }

    LaunchedEffect(Unit) {
        if (skipIntro) return@LaunchedEffect

        clubCardVisibility = true
        delay(400.milliseconds)
        showTopBarBackground = true
        delay(600.milliseconds)
        loginButtonVisibility = true
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = if (closingPanels) Color.Transparent else MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = {
            if (!state.isLoginSuccessful) SlidingSnackbarHost(snackbarHostState)
        },
        topBar = {
            ProgressTopAppBar(
                modifier = authPanel(panelProgress, upward = true),
                showBackground = showTopBarBackground,
                visibilityScope = visibilityScope,
                backgroundEnterDelayMillis = if (skipIntro) 0 else 800,
                sharedTransitionScope = if (closingPanels || state.isLoginSuccessful) null else this,
                title = stringResource(R.string.login_title),
                showProgress = state.isLoading,
                onProgressIndeterminateChanged = { progressIsIndeterminate = it },
                steps = IntArray(1) { -1 },
                scrollBehavior = scrollBehavior,
            )
        }
    ) { innerPadding ->
        AuthFormLayout(
            contentPadding = innerPadding,
            description = stringResource(R.string.login_description),
            modifier = authPanel(panelProgress, upward = false)
                .background(MaterialTheme.colorScheme.background),
            bottomAction = {
                AnimatedBottomButton(
                    visible = loginButtonVisibility && canEdit,
                    onClick = {
                        focusManager.clearFocus()
                        event(LoginViewEvent.LoginClicked)
                    },
                    text = stringResource(R.string.login_title),
                    enabled = canEdit
                )
            }
        ) {
            AnimatedVisibility(
                visible = clubCardVisibility,
                enter = slideInHorizontally(
                    initialOffsetX = { fullWidth -> -fullWidth },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
                )
            ) {
                LoginClubCard(
                    showSuccess = autofillCommitted && state.isLoginSuccessful && !progressIsIndeterminate,
                    shortcutEnabled = canEdit,
                    onHomeShortcut = {
                        autofillManager?.cancel()
                        onHomeShortcut()
                    },
                    onSuccessFinished = { event(LoginViewEvent.SuccessAnimationFinished) },
                    avatarModifier = memberAvatarSharedElement(visibilityScope)
                ) {
                    OutlinedTextField(
                        value = state.email,
                        onValueChange = { event(LoginViewEvent.EmailChanged(it)) },
                        label = { Text(stringResource(R.string.auth_email)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        enabled = canEdit,
                        leadingIcon = { Icon(Icons.Rounded.Email, null) },
                        isError = emailError != null,
                        supportingText = emailError?.let { message -> { Text(stringResource(message)) } },
                        modifier = emailFeedback
                            .semantics { contentType = ContentType.Username }
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    )

                    PasswordField(
                        value = state.password,
                        onValueChange = { event(LoginViewEvent.PasswordChanged(it)) },
                        label = stringResource(R.string.auth_password),
                        enabled = canEdit,
                        imeAction = ImeAction.Done,
                        error = state.fieldErrors[FormField.PASSWORD]?.let { stringResource(it) },
                        modifier = passwordFeedback
                            .semantics { contentType = ContentType.Password }
                            .fillMaxWidth()
                    )
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        TextButton(
                            enabled = canEdit,
                            onClick = {
                                focusManager.clearFocus()
                                autofillManager?.cancel()
                                onForgotPassword(state.email)
                            },
                            modifier = passwordResetBounds(visibilityScope)
                        ) {
                            Text(stringResource(R.string.login_forgot_password))
                        }
                    }
                }
            }

            TextDivider(
                text = stringResource(R.string.login_divider_or),
                thickness = 4.dp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )

            OutlinedButton(
                onClick = {
                    autofillManager?.cancel()
                    onRegisterClick()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "register_container"),
                        animatedVisibilityScope = visibilityScope,
                        enter = fadeIn(tween(500)),
                        exit = fadeOut(tween(500)),
                        boundsTransform = { _, _ -> tween(500) },
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                        clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(50))
                    ),
                enabled = canEdit
            ) {
                Text(stringResource(R.string.login_create_account))
            }
        }
    }
}

@Composable
fun SharedTransitionScope.LoginScreenRoot(
    visibilityScope: AnimatedVisibilityScope,
    onNavigateToRegister: () -> Unit,
    onNavigateToPasswordReset: (String) -> Unit,
    onNavigateToHome: () -> Unit,
    onHomeShortcut: () -> Unit,
    modifier: Modifier = Modifier,
    closePanelsOnEnter: Boolean = false,
    passwordChanged: Boolean = false,
    resetNotice: Int = 0,
    resetEmail: String = "",
    viewModel: LoginViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val passwordChangedMessage = stringResource(R.string.login_password_changed)
    val transition = visibilityScope.transition
    val entered = transition.currentState == EnterExitState.Visible &&
        transition.targetState == EnterExitState.Visible
    var passwordChangeShown by rememberSaveable { mutableStateOf(false) }
    var lastResetNotice by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(passwordChanged, resetNotice, entered, lifecycleOwner, passwordChangedMessage) {
        if (!entered) return@LaunchedEffect

        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (resetNotice > lastResetNotice) {
                lastResetNotice = resetNotice
                if (resetEmail.isNotBlank()) viewModel.onEvent(LoginViewEvent.PasswordReset(resetEmail))
                snackbarHostState.showSnackbar(SuccessSnackbarVisuals(passwordChangedMessage))
            } else if (passwordChanged && !passwordChangeShown) {
                passwordChangeShown = true
                snackbarHostState.showSnackbar(SuccessSnackbarVisuals(passwordChangedMessage))
            }
        }
    }

    LaunchedEffect(viewModel.effect, lifecycleOwner, resources) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effect.collect { effect ->
                when (effect) {
                    is LoginViewEffect.ShowError -> this@repeatOnLifecycle.launch {
                        snackbarHostState.showSnackbar(effect.message.resolve(resources))
                    }
                    is LoginViewEffect.NavigateToHome -> onNavigateToHome()
                }
            }
        }
    }

    LoginScreen(
        state = state,
        event = viewModel::onEvent,
        onRegisterClick = onNavigateToRegister,
        onForgotPassword = onNavigateToPasswordReset,
        visibilityScope = visibilityScope,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        onHomeShortcut = onHomeShortcut,
        closePanelsOnEnter = closePanelsOnEnter
    )
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    SloukaTheme {
        SharedTransitionLayout {
            AnimatedVisibility(visible = true) {
                LoginScreen(
                    state = LoginViewState(
                        email = stringResource(R.string.preview_auth_email),
                        isLoading = false
                    ),
                    event = {},
                    onRegisterClick = {},
                    visibilityScope = this,
                    modifier = Modifier
                        .fillMaxSize()
                )
            }
        }
    }
}
