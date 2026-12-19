package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.animations.PredictiveBackAnimation
import com.slouka.app.ui.animations.revealContainer
import com.slouka.app.ui.navigation.AboutRoute
import com.slouka.app.ui.navigation.AccountRoute
import com.slouka.app.ui.navigation.AccountSectionRoute
import com.slouka.app.ui.navigation.AnimationSettingsRoute
import com.slouka.app.ui.navigation.AppSettingsRoute
import com.slouka.app.ui.navigation.AppSettingsSectionRoute
import com.slouka.app.ui.navigation.GeneralSettingsRoute
import com.slouka.app.ui.navigation.PasswordChangeRoute
import com.slouka.app.ui.navigation.SessionsRoute
import com.slouka.app.ui.navigation.TimezoneRoute
import com.slouka.app.ui.navigation.TipsSettingsRoute
import com.slouka.app.ui.screens.about.AboutScreenRoot
import com.slouka.app.ui.screens.account.AccountPanes
import com.slouka.app.ui.screens.account.AccountScreenRoot
import com.slouka.app.ui.screens.account.password.PasswordChangeScreenRoot
import com.slouka.app.ui.screens.account.timezone.TimezoneScreenRoot
import com.slouka.app.ui.screens.home.model.AccountMenuDestination
import com.slouka.app.ui.screens.sessions.SessionsScreenRoot
import com.slouka.app.ui.screens.settings.AppSettingsScreenRoot
import com.slouka.app.ui.screens.settings.AppSettingsSections
import com.slouka.app.ui.views.settings.GroupedListDefaults
import kotlin.math.roundToInt

private const val AccountSettingTransitionMillis = 400

@Composable
internal fun AccountMenuDestinationDialog(
    destination: AccountMenuDestination?,
    bounds: Rect?,
    onDismiss: () -> Unit
) {
    var wasOpen by rememberSaveable { mutableStateOf(false) }
    var displayedDestination by remember { mutableStateOf<AccountMenuDestination?>(null) }
    var displayedBounds by remember { mutableStateOf(Rect.Zero) }
    LaunchedEffect(destination, bounds) {
        if (destination != null && bounds != null && !bounds.isEmpty) {
            displayedDestination = destination
            displayedBounds = bounds
        }
    }
    val shownDestination = displayedDestination ?: return

    val navigation = rememberNavController()
    val expanded by rememberUpdatedState(currentAppWindowInfo().useAccountPanes)
    var navigationBlocked by remember { mutableStateOf(false) }
    val onNavigationBlocked: (Boolean) -> Unit = remember { { navigationBlocked = it } }
    val goBack by rememberUpdatedState<() -> Unit> {
        if (destination != null && !navigationBlocked) {
            if (!expanded && navigation.previousBackStackEntry != null) navigation.popBackStack() else onDismiss()
        }
    }
    Dialog(
        onDismissRequest = goBack,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val window = (LocalView.current.parent as DialogWindowProvider).window
        SideEffect {
            window.setDimAmount(0f)
            window.setWindowAnimations(0)
        }
        val progress = remember { Animatable(if (destination != null && wasOpen) 1f else 0f) }
        val settingAnchors = remember { mutableStateMapOf<AccountSectionRoute, Pair<Rect, RoundedCornerShape>>() }
        var windowOrigin by remember { mutableStateOf(Offset.Unspecified) }
        val entry by navigation.currentBackStackEntryAsState()
        val current = entry?.destination
        val atRoot = expanded || current?.hasRoute<AccountRoute>() == true || current?.hasRoute<AppSettingsRoute>() == true
        val selectedSection = when {
            !expanded -> null
            current?.hasRoute<PasswordChangeRoute>() == true -> PasswordChangeRoute
            current?.hasRoute<SessionsRoute>() == true -> SessionsRoute
            current?.hasRoute<AnimationSettingsRoute>() == true -> AnimationSettingsRoute
            current?.hasRoute<TipsSettingsRoute>() == true -> TipsSettingsRoute
            current?.hasRoute<AboutRoute>() == true -> AboutRoute
            shownDestination == AccountMenuDestination.APP_SETTINGS -> GeneralSettingsRoute
            else -> TimezoneRoute
        }
        val settingModifier: (AccountSectionRoute, RoundedCornerShape) -> Modifier = { route, shape ->
            Modifier.onGloballyPositioned { coordinates ->
                val bounds = coordinates.boundsInRoot()
                if (!bounds.isEmpty) settingAnchors[route] = bounds to shape
            }
        }
        val openSetting: (AccountSectionRoute) -> Unit = { route ->
            val active = navigation.currentDestination
            if (active != null && destination != null && !navigationBlocked && !active.hasRoute(route::class)) {
                val root = navigation.graph.startDestinationId
                if (expanded || active.id == root) navigation.navigate(route) { popUpTo(root) }
            }
        }
        LaunchedEffect(expanded, entry) {
            if (destination == null || current == null) return@LaunchedEffect
            when {
                expanded && current.hasRoute<AccountRoute>() -> openSetting(TimezoneRoute)
                expanded && current.hasRoute<AppSettingsRoute>() -> openSetting(GeneralSettingsRoute)
                !expanded && shownDestination == AccountMenuDestination.APP_SETTINGS &&
                    !current.hasRoute<AppSettingsRoute>() && !current.hasRoute<AboutRoute>() ->
                    navigation.popBackStack(AppSettingsRoute, inclusive = false)
            }
        }
        LaunchedEffect(destination, windowOrigin.isSpecified) {
            if (windowOrigin.isSpecified) {
                val target = if (destination == null) 0f else 1f
                if (progress.value != target) {
                    val duration = if (destination == null) (500 * progress.value).roundToInt() else 500
                    progress.animateTo(target, tween(duration))
                }
                wasOpen = destination != null
            }
            if (destination == null) {
                navigation.popBackStack(navigation.graph.id, inclusive = true)
                displayedDestination = null
            }
        }

        val colors = MaterialTheme.colorScheme
        val startingShape = GroupedListDefaults.itemShape(
            index = shownDestination.ordinal,
            count = AccountMenuDestination.entries.size + 1
        )
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { windowOrigin = it.localToScreen(Offset.Zero) }
                .revealContainer(
                    anchor = { if (windowOrigin.isSpecified) displayedBounds.translate(-windowOrigin) else null },
                    shape = startingShape,
                    container = colors.surfaceContainerHigh,
                    background = colors.background,
                    progress = { progress.value }
                )
        ) {
            val startDestination = when (shownDestination) {
                AccountMenuDestination.ACCOUNT -> AccountRoute
                AccountMenuDestination.APP_SETTINGS -> AppSettingsRoute
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val fraction = progress.value
                        alpha = fraction
                        if (windowOrigin.isSpecified) {
                            translationX = (displayedBounds.left - windowOrigin.x) * (1f - fraction)
                            translationY = (displayedBounds.top - windowOrigin.y) * (1f - fraction)
                        }
                    }
                    .background(colors.background)
            ) {
                AccountPanes(expanded, sections = {
                    if (entry == null) return@AccountPanes
                    val isInteractive = destination != null && !navigationBlocked && atRoot
                    val listModifier = if (atRoot) Modifier else Modifier.clearAndSetSemantics {
                        hideFromAccessibility()
                    }
                    // Keep the list visible while the destination is composed and laid out above it.
                    Box(listModifier.fillMaxSize()) {
                        when {
                            shownDestination == AccountMenuDestination.ACCOUNT -> {
                                val accountEntry = remember(entry) { navigation.getBackStackEntry(AccountRoute) }
                                AccountScreenRoot(
                                    onBack = goBack,
                                    onSessionsClick = { openSetting(SessionsRoute) },
                                    onPasswordChangeClick = { openSetting(PasswordChangeRoute) },
                                    onTimezoneClick = { openSetting(TimezoneRoute) },
                                    selectedSection = selectedSection,
                                    settingModifier = settingModifier,
                                    isInteractive = isInteractive,
                                    viewModel = hiltViewModel(accountEntry)
                                )
                            }
                            selectedSection is AppSettingsSectionRoute -> AppSettingsSections(
                                selected = selectedSection,
                                onBack = goBack,
                                onSelect = openSetting,
                                settingModifier = settingModifier,
                                enabled = isInteractive
                            )
                            else -> {
                                val settingsEntry = remember(entry) { navigation.getBackStackEntry(AppSettingsRoute) }
                                AppSettingsScreenRoot(
                                    onBack = goBack,
                                    onAbout = { openSetting(AboutRoute) },
                                    aboutModifier = settingModifier(AboutRoute, GroupedListDefaults.itemShape(0, 1)),
                                    viewModel = hiltViewModel(settingsEntry)
                                )
                            }
                        }
                    }
                }) {
                    val settingsDetail: @Composable AnimatedVisibilityScope.(AppSettingsSectionRoute) -> Unit = { route ->
                        if (expanded) {
                            val settingsEntry = remember { navigation.getBackStackEntry(AppSettingsRoute) }
                            AccountSettingDestination(settingAnchors[route], this, expanded) {
                                AppSettingsScreenRoot(onBack = null, section = route, viewModel = hiltViewModel(settingsEntry))
                            }
                        }
                    }
                    NavHost(
                        navController = navigation,
                        startDestination = startDestination,
                        enterTransition = { EnterTransition.None },
                        exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
                        popEnterTransition = { EnterTransition.None },
                        popExitTransition = { ExitTransition.None },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable<AccountRoute> {}
                        composable<SessionsRoute> {
                            AccountSettingDestination(settingAnchors[SessionsRoute], this, expanded) {
                                SessionsScreenRoot(
                                    onBack = if (expanded) null else goBack,
                                    onNavigationBlocked = onNavigationBlocked
                                )
                            }
                        }
                        composable<PasswordChangeRoute> {
                            AccountSettingDestination(settingAnchors[PasswordChangeRoute], this, expanded) {
                                PasswordChangeScreenRoot(
                                    onBack = if (expanded) null else goBack,
                                    onNavigationBlocked = onNavigationBlocked
                                )
                            }
                        }
                        composable<TimezoneRoute> {
                            AccountSettingDestination(settingAnchors[TimezoneRoute], this, expanded) {
                                TimezoneScreenRoot(
                                    onBack = if (expanded) null else goBack,
                                    onNavigationBlocked = onNavigationBlocked
                                )
                            }
                        }
                        composable<AppSettingsRoute> {}
                        composable<GeneralSettingsRoute> { settingsDetail(GeneralSettingsRoute) }
                        composable<AnimationSettingsRoute> { settingsDetail(AnimationSettingsRoute) }
                        composable<TipsSettingsRoute> { settingsDetail(TipsSettingsRoute) }
                        composable<AboutRoute> {
                            AccountSettingDestination(settingAnchors[AboutRoute], this, expanded) {
                                AboutScreenRoot(onBack = if (expanded) null else goBack)
                            }
                        }
                    }
                }
            }
        }
        // A wide detail is a sibling of the list. Back closes the whole account surface.
        PredictiveBackAnimation(
            enabled = destination != null && windowOrigin.isSpecified && atRoot && !navigationBlocked,
            progress = progress,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun AccountSettingDestination(
    anchor: Pair<Rect, RoundedCornerShape>?,
    visibilityScope: AnimatedVisibilityScope,
    expanded: Boolean,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var origin by remember { mutableStateOf(Offset.Unspecified) }
    val opening = remember { Animatable(if (anchor == null) 1f else 0f) }
    val transition = visibilityScope.transition
    val motion = tween<Float>(AccountSettingTransitionMillis, easing = FastOutSlowInEasing)
    val navigationProgress by transition.animateFloat(
        transitionSpec = { motion },
        label = "account_setting_reveal"
    ) { if (it == EnterExitState.Visible) 1f else 0f }
    val target = transition.targetState
    LaunchedEffect(origin.isSpecified, target) {
        if (origin.isSpecified && target == EnterExitState.Visible) {
            opening.animateTo(1f, motion)
        }
    }

    // Keep the previous pane underneath until its replacement has unfolded over it.
    val reveal = {
        if (expanded && target == EnterExitState.PostExit) opening.value
        else minOf(opening.value, navigationProgress)
    }
    val revealModifier = anchor?.let { (bounds, shape) ->
        Modifier.revealContainer(
            anchor = { if (origin.isSpecified) bounds.translate(-origin) else null },
            shape = shape,
            container = colors.surfaceContainerHigh,
            background = colors.background,
            progress = reveal
        )
    } ?: Modifier
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(Unit) { /* Keep taps on empty detail space away from the list underneath. */ }
            .then(revealModifier)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    alpha = reveal()
                }
        ) {
            content()
        }
    }
}
