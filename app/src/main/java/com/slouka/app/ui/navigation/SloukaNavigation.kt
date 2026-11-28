package com.slouka.app.ui.navigation

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavDestination.Companion.hasRoute
import com.slouka.app.ui.screens.account.AccountScreenRoot
import com.slouka.app.ui.screens.account.password.PasswordChangeScreenRoot
import com.slouka.app.ui.screens.home.HomeScreenRoot
import com.slouka.app.ui.screens.home.model.HomeViewModel
import com.slouka.app.ui.screens.sessions.SessionsScreenRoot
import com.slouka.app.ui.screens.settings.AppSettingsScreenRoot
import com.slouka.app.ui.screens.login.LoginScreenRoot
import com.slouka.app.ui.screens.passwordreset.PasswordResetCodeScreen
import com.slouka.app.ui.screens.passwordreset.PasswordResetEmailScreen
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewModel
import com.slouka.app.ui.screens.register.RegisterScreenRoot
import com.slouka.app.ui.animations.AuthPanelTransitionMillis
import com.slouka.app.ui.animations.PasswordResetTransitionMillis
import com.slouka.app.ui.views.decos.memberAvatarSharedElement
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

@Composable
fun SloukaNavigation(
    startDestination: Any,
    allowHome: Boolean,
    animateLogout: Boolean,
    passwordChangePending: Boolean,
    passwordChanged: Boolean,
    onHomeOpened: () -> Unit
) {
    val controller = rememberNavController()
    val homeAllowed = rememberUpdatedState(allowHome)
    val logoutAnimationAllowed = rememberUpdatedState(animateLogout)
    var playMemberAvatarTransition by remember { mutableStateOf(false) }
    var closeLoginPanels by remember { mutableStateOf(false) }
    var revealHomeOnEnter by rememberSaveable { mutableStateOf(startDestination == HomeRoute) }
    var resetEmail by remember { mutableStateOf("") }
    var resetNotice by rememberSaveable { mutableIntStateOf(0) }
    val openHome = { fromClubCard: Boolean ->
        playMemberAvatarTransition = fromClubCard
        revealHomeOnEnter = true
        resetEmail = ""
        resetNotice = 0
        onHomeOpened()
        controller.navigate(HomeRoute) {
            popUpTo(LoginRoute) { inclusive = true }
        }
    }
    val returnToLogin = {
        val currentDestination = controller.currentDestination
        if (currentDestination?.hasRoute<LoginRoute>() != true) {
            closeLoginPanels = !passwordChanged && currentDestination?.hasRoute<HomeRoute>() == true
            playMemberAvatarTransition = false
            controller.navigate(LoginRoute) {
                popUpTo(controller.graph.id)
                launchSingleTop = true
            }
        }
    }

    SharedTransitionLayout {
        NavHost(
            navController = controller,
            startDestination = startDestination
        ) {
            composable<LoginRoute>(
                enterTransition = {
                    when {
                        passwordChanged -> fadeIn(tween(180))
                        closeLoginPanels && initialState.destination.hasRoute<HomeRoute>() -> EnterTransition.None
                        else -> fadeIn(tween(500))
                    }
                },
                exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { fadeOut(tween(500)) }
            ) {
                val entered = transition.currentState == EnterExitState.Visible
                LaunchedEffect(entered) {
                    if (entered) closeLoginPanels = false
                }
                LoginScreenRoot(
                    visibilityScope = this,
                    onNavigateToRegister = {
                        controller.navigate(RegisterRoute)
                    },
                    onNavigateToPasswordReset = { email ->
                        resetEmail = email
                        controller.navigate(PasswordResetRoute) { launchSingleTop = true }
                    },
                    onNavigateToHome = { openHome(true) },
                    onHomeShortcut = { openHome(false) },
                    closePanelsOnEnter = closeLoginPanels,
                    passwordChanged = passwordChanged,
                    resetNotice = resetNotice,
                    resetEmail = resetEmail
                )
            }

            navigation<PasswordResetRoute>(startDestination = PasswordResetEmailRoute) {
                composable<PasswordResetEmailRoute>(
                    enterTransition = { fadeIn(tween(PasswordResetTransitionMillis)) },
                    exitTransition = { fadeOut(tween(280)) },
                    popEnterTransition = { fadeIn(tween(300)) },
                    popExitTransition = { fadeOut(tween(PasswordResetTransitionMillis)) }
                ) { entry ->
                    val parent = remember(entry) { controller.getBackStackEntry(PasswordResetRoute) }
                    val viewModel: PasswordResetViewModel = hiltViewModel(parent)
                    PasswordResetEmailScreen(
                        viewModel = viewModel,
                        initialEmail = resetEmail,
                        visibilityScope = this,
                        onBack = { controller.popBackStack() },
                        onCodeReady = { controller.navigate(PasswordResetCodeRoute) { launchSingleTop = true } }
                    )
                }
                composable<PasswordResetCodeRoute>(
                    enterTransition = { fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 16 } },
                    popExitTransition = { fadeOut(tween(300)) + slideOutVertically(tween(300)) { it / 16 } }
                ) { entry ->
                    val parent = remember(entry) { controller.getBackStackEntry(PasswordResetRoute) }
                    val viewModel: PasswordResetViewModel = hiltViewModel(parent)
                    PasswordResetCodeScreen(
                        viewModel = viewModel,
                        visibilityScope = this,
                        onBack = { controller.popBackStack() },
                        onPasswordReset = { email ->
                            resetEmail = email
                            resetNotice++
                            controller.popBackStack(LoginRoute, inclusive = false)
                        }
                    )
                }
            }

            composable<RegisterRoute>(
                enterTransition = { fadeIn(tween(500)) },
                exitTransition = {
                    if (targetState.destination.hasRoute<HomeRoute>()) {
                        ExitTransition.KeepUntilTransitionsFinished
                    } else {
                        fadeOut(tween(500))
                    }
                },
                popEnterTransition = { fadeIn(tween(500)) },
                popExitTransition = { fadeOut(tween(500)) }
            ) {
                RegisterScreenRoot(
                    visibilityScope = this,
                    onNavigateBack = { controller.popBackStack() },
                    onNavigateToHome = { openHome(false) }
                )
            }

            composable<HomeRoute>(
                enterTransition = {
                    if (initialState.destination.hasRoute<LoginRoute>() ||
                        initialState.destination.hasRoute<RegisterRoute>()
                    ) {
                        fadeIn(tween(AuthPanelTransitionMillis))
                    } else null
                },
                exitTransition = {
                    when {
                        passwordChanged -> ExitTransition.None
                        closeLoginPanels && targetState.destination.hasRoute<LoginRoute>() -> {
                            ExitTransition.KeepUntilTransitionsFinished
                        }
                        else -> null
                    }
                }
            ) {
                val viewModel: HomeViewModel = hiltViewModel()
                val menu by viewModel.accountMenu.collectAsStateWithLifecycle()
                val finishingLogout = !homeAllowed.value && logoutAnimationAllowed.value && menu.isLoggingOut
                HomeDestination(
                    allowed = homeAllowed.value,
                    onSessionMissing = returnToLogin,
                    keepContentOnExit = !passwordChanged,
                    waitForExit = finishingLogout
                ) {
                    val animateOnEnter = remember { revealHomeOnEnter }
                    val keepAvatarInPlace = remember { playMemberAvatarTransition }
                    val finished = transition.currentState == EnterExitState.Visible && !isTransitionActive
                    LaunchedEffect(finished) {
                        if (finished) {
                            playMemberAvatarTransition = false
                            revealHomeOnEnter = false
                        }
                    }
                    HomeScreenRoot(
                        viewModel = viewModel,
                        avatarModifier = memberAvatarSharedElement(this),
                        showPageContent = !animateOnEnter || finished,
                        isInteractive = homeAllowed.value,
                        finishingLogout = finishingLogout,
                        finishingPasswordChange = passwordChangePending,
                        animateOnEnter = animateOnEnter,
                        keepAvatarInPlace = keepAvatarInPlace
                    )
                }
            }

            // Keep these entries for back stacks saved before the account menu owned its navigation.
            composable<SessionsRoute> {
                HomeDestination(homeAllowed.value, returnToLogin) {
                    SessionsScreenRoot(onBack = { controller.popBackStack() })
                }
            }

            composable<AccountRoute> {
                HomeDestination(homeAllowed.value, returnToLogin) {
                    AccountScreenRoot(
                        onBack = { controller.popBackStack() },
                        onSessionsClick = { controller.navigate(SessionsRoute) },
                        onPasswordChangeClick = { controller.navigate(PasswordChangeRoute) }
                    )
                }
            }

            composable<PasswordChangeRoute> {
                HomeDestination(homeAllowed.value, returnToLogin) {
                    PasswordChangeScreenRoot(onBack = { controller.popBackStack() })
                }
            }

            composable<AppSettingsRoute> {
                HomeDestination(homeAllowed.value, returnToLogin) {
                    AppSettingsScreenRoot(onBack = { controller.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun HomeDestination(
    allowed: Boolean,
    onSessionMissing: () -> Unit,
    keepContentOnExit: Boolean = false,
    waitForExit: Boolean = false,
    content: @Composable () -> Unit
) {
    var wasAllowed by remember { mutableStateOf(allowed) }

    LaunchedEffect(allowed, waitForExit) {
        if (allowed) wasAllowed = true else if (!waitForExit) onSessionMissing()
    }

    if (allowed || waitForExit || (keepContentOnExit && wasAllowed)) content()
}
