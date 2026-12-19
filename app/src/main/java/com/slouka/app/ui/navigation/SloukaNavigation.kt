package com.slouka.app.ui.navigation

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.withResumed
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.slouka.app.BuildConfig
import com.slouka.app.ui.animations.AuthPanelTransitionMillis
import com.slouka.app.ui.animations.PasswordResetTransitionMillis
import com.slouka.app.ui.animations.RegistrationTransitionMillis
import com.slouka.app.ui.onboarding.OnboardingHost
import com.slouka.app.ui.screens.about.AboutScreenRoot
import com.slouka.app.ui.screens.account.AccountScreenRoot
import com.slouka.app.ui.screens.account.password.PasswordChangeScreenRoot
import com.slouka.app.ui.screens.account.timezone.TimezoneScreenRoot
import com.slouka.app.ui.screens.deckcards.model.DeckCardsViewEvent
import com.slouka.app.ui.screens.deckcards.model.DeckCardsViewModel
import com.slouka.app.ui.screens.home.HomeScreenRoot
import com.slouka.app.ui.screens.home.model.HomePage
import com.slouka.app.ui.screens.home.model.HomeViewEvent
import com.slouka.app.ui.screens.home.model.HomeViewModel
import com.slouka.app.ui.screens.home.parts.DeckCopyFlight
import com.slouka.app.ui.screens.home.parts.DeckCopyOverlay
import com.slouka.app.ui.screens.login.LoginScreenRoot
import com.slouka.app.ui.screens.passwordreset.PasswordResetScreen
import com.slouka.app.ui.screens.register.RegisterScreenRoot
import com.slouka.app.ui.screens.sessions.SessionsScreenRoot
import com.slouka.app.ui.screens.settings.AppSettingsScreenRoot
import com.slouka.app.ui.screens.shareddeck.SharedDeckScreenRoot
import com.slouka.app.ui.views.decos.memberAvatarSharedElement

private const val OpenDecksAfterClone = "open_decks_after_clone"

@Composable
fun SloukaNavigation(
    startDestination: Any,
    allowHome: Boolean,
    animateLogout: Boolean,
    passwordChangePending: Boolean,
    passwordChanged: Boolean,
    onHomeOpened: () -> Unit,
    pendingPractice: Boolean = false,
    onPracticeOpened: () -> Unit = {},
    pendingSharedDeck: String? = null,
    onSharedDeckOpened: (String) -> Unit = {},
    onSharedDeckSignInRequired: (String) -> Unit = {}
) {
    val controller = rememberNavController()
    val currentEntry by controller.currentBackStackEntryAsState()
    val homeAllowed = rememberUpdatedState(allowHome)
    val logoutAnimationAllowed = rememberUpdatedState(animateLogout)
    var playMemberAvatarTransition by remember { mutableStateOf(false) }
    var closeLoginPanels by remember { mutableStateOf(false) }
    var revealHomeOnEnter by rememberSaveable { mutableStateOf(startDestination == HomeRoute) }
    var resetEmail by remember { mutableStateOf("") }
    var resetNotice by rememberSaveable { mutableIntStateOf(0) }
    var deckCopyFlight by remember { mutableStateOf<DeckCopyFlight?>(null) }
    var navigationOrigin by remember { mutableStateOf(Offset.Unspecified) }
    val openMyDecks = {
        val home = controller.getBackStackEntry(HomeRoute)
        home.savedStateHandle[OpenDecksAfterClone] = true
        controller.popBackStack(HomeRoute, inclusive = false)
    }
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
            deckCopyFlight = null
            closeLoginPanels = !passwordChanged && currentDestination?.hasRoute<HomeRoute>() == true
            playMemberAvatarTransition = false
            controller.navigate(LoginRoute) {
                popUpTo(controller.graph.id)
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(allowHome, pendingPractice, currentEntry) {
        if (allowHome && pendingPractice && currentEntry?.destination?.hasRoute<HomeRoute>() == false) {
            controller.popBackStack(HomeRoute, inclusive = false)
        }
    }

    LaunchedEffect(allowHome, pendingSharedDeck, currentEntry) {
        val deckId = pendingSharedDeck ?: return@LaunchedEffect
        val entry = currentEntry ?: return@LaunchedEffect
        val showsSharedDeck = entry.destination.hasRoute<SharedDeckRoute>()
        if (!allowHome || entry.destination.hasRoute<LoginRoute>() || entry.destination.hasRoute<RegisterRoute>() ||
            entry.destination.hasRoute<PasswordResetRoute>()
        ) return@LaunchedEffect

        entry.lifecycle.withResumed {
            if (homeAllowed.value && controller.currentBackStackEntry == entry) {
                if (!showsSharedDeck || entry.toRoute<SharedDeckRoute>().deckId != deckId) {
                    deckCopyFlight = null
                    controller.navigate(SharedDeckRoute(deckId)) {
                        if (showsSharedDeck) popUpTo(entry.destination.id) { inclusive = true }
                    }
                }
                onSharedDeckOpened(deckId)
            }
        }
    }

    SharedTransitionLayout(Modifier.onGloballyPositioned { navigationOrigin = it.localToScreen(Offset.Zero) }) {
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
                    onHomeShortcut = if (BuildConfig.DEBUG) ({ openHome(false) }) else null,
                    closePanelsOnEnter = closeLoginPanels,
                    passwordChanged = passwordChanged,
                    resetNotice = resetNotice,
                    resetEmail = resetEmail
                )
            }

            composable<PasswordResetRoute>(
                enterTransition = { fadeIn(tween(PasswordResetTransitionMillis)) },
                popExitTransition = { fadeOut(tween(PasswordResetTransitionMillis)) }
            ) {
                PasswordResetScreen(
                    initialEmail = resetEmail,
                    visibilityScope = this,
                    onBack = { controller.popBackStack() },
                    onPasswordReset = { email ->
                        resetEmail = email
                        resetNotice++
                        controller.popBackStack(LoginRoute, inclusive = false)
                    }
                )
            }

            composable<RegisterRoute>(
                enterTransition = { fadeIn(tween(RegistrationTransitionMillis)) },
                exitTransition = {
                    if (targetState.destination.hasRoute<HomeRoute>()) {
                        ExitTransition.KeepUntilTransitionsFinished
                    } else {
                        fadeOut(tween(RegistrationTransitionMillis))
                    }
                },
                popEnterTransition = { fadeIn(tween(RegistrationTransitionMillis)) },
                popExitTransition = { fadeOut(tween(RegistrationTransitionMillis)) }
            ) {
                val autofill = LocalAutofillManager.current
                DisposableEffect(controller, autofill) {
                    onDispose {
                        if (controller.currentDestination?.hasRoute<LoginRoute>() == true) autofill?.cancel()
                    }
                }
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
            ) { entry ->
                val viewModel: HomeViewModel = hiltViewModel()
                LaunchedEffect(entry, viewModel) {
                    entry.savedStateHandle.getStateFlow(OpenDecksAfterClone, false).collect { openDecks ->
                        if (openDecks) {
                            viewModel.onEvent(HomeViewEvent.PageSelected(HomePage.DECKS))
                            entry.savedStateHandle[OpenDecksAfterClone] = false
                        }
                    }
                }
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
                    OnboardingHost(viewModel) {
                        HomeScreenRoot(
                            viewModel = viewModel,
                            pendingPractice = pendingPractice,
                            onPracticeOpened = onPracticeOpened,
                            avatarModifier = memberAvatarSharedElement(this),
                            showPageContent = !animateOnEnter || finished,
                            isInteractive = homeAllowed.value && transition.targetState == EnterExitState.Visible,
                            finishingLogout = finishingLogout,
                            finishingPasswordChange = passwordChangePending,
                            animateOnEnter = animateOnEnter,
                            keepAvatarInPlace = keepAvatarInPlace,
                            arrivingDeckId = deckCopyFlight?.deck?.id,
                            onDeckArrivalPositioned = { bounds -> deckCopyFlight?.target = bounds }
                        )
                    }
                }
            }

            composable<SharedDeckRoute> { entry ->
                HomeDestination(homeAllowed.value, onSessionMissing = {
                    onSharedDeckSignInRequired(entry.toRoute<SharedDeckRoute>().deckId)
                    returnToLogin()
                }) {
                    SharedDeckScreenRoot(
                        onBack = { controller.popBackStack() },
                        onMyDecks = { openMyDecks() },
                        onCopyAssembled = { deck, bounds ->
                            deckCopyFlight = DeckCopyFlight(deck, bounds)
                            openMyDecks()
                        }
                    )
                }
            }

            // Migrate a restored deck screen from the previous navigation structure.
            composable<DeckCardsRoute>(exitTransition = { ExitTransition.None }) { entry ->
                HomeDestination(homeAllowed.value, returnToLogin) {
                    val homeEntry = remember(entry) { controller.getBackStackEntry(HomeRoute) }
                    val homeViewModel: HomeViewModel = hiltViewModel(homeEntry)
                    val cardsViewModel: DeckCardsViewModel = hiltViewModel(homeEntry)
                    LaunchedEffect(entry) {
                        val deck = entry.toRoute<DeckCardsRoute>()
                        cardsViewModel.onEvent(DeckCardsViewEvent.DeckSelected(deck.deckId, deck.deckName))
                        homeViewModel.onEvent(HomeViewEvent.DeckOpened(deck.deckId))
                        controller.popBackStack()
                    }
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
                        onPasswordChangeClick = { controller.navigate(PasswordChangeRoute) },
                        onTimezoneClick = { controller.navigate(TimezoneRoute) }
                    )
                }
            }

            composable<PasswordChangeRoute> {
                HomeDestination(homeAllowed.value, returnToLogin) {
                    PasswordChangeScreenRoot(onBack = { controller.popBackStack() })
                }
            }

            composable<TimezoneRoute> {
                HomeDestination(homeAllowed.value, returnToLogin) {
                    TimezoneScreenRoot(onBack = { controller.popBackStack() })
                }
            }

            composable<AppSettingsRoute> {
                HomeDestination(homeAllowed.value, returnToLogin) {
                    AppSettingsScreenRoot(
                        onBack = { controller.popBackStack() },
                        onAbout = { controller.navigate(AboutRoute) { launchSingleTop = true } }
                    )
                }
            }

            composable<AboutRoute> {
                HomeDestination(homeAllowed.value, returnToLogin) {
                    AboutScreenRoot(onBack = { controller.popBackStack() })
                }
            }
        }
        deckCopyFlight?.let { flight ->
            DeckCopyOverlay(flight, navigationOrigin, Modifier.fillMaxSize()) {
                if (deckCopyFlight === flight) deckCopyFlight = null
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
