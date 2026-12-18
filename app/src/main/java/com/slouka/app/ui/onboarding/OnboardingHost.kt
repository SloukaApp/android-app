package com.slouka.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.ui.hints.HintsViewModel
import com.slouka.app.ui.hints.LocalHints
import com.slouka.app.ui.screens.home.model.AccountMenuDestination
import com.slouka.app.ui.screens.home.model.HomePage
import com.slouka.app.ui.screens.home.model.HomeViewEvent
import com.slouka.app.ui.screens.home.model.HomeViewModel

@Composable
internal fun OnboardingHost(
    home: HomeViewModel,
    viewModel: OnboardingViewModel = hiltViewModel(),
    hints: HintsViewModel = hiltViewModel(),
    content: @Composable () -> Unit
) {
    val state = viewModel.state.collectAsStateWithLifecycle()
    val screen by home.state.collectAsStateWithLifecycle()
    val animated = rememberUpdatedState(screen.dynamicFlameEnabled)
    val scope = remember(viewModel, home) {
        OnboardingScope(state, animated, viewModel::onEvent) {
            home.returnToDashboard()
            viewModel.onEvent(OnboardingViewEvent.Replay)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    CompositionLocalProvider(LocalOnboarding provides scope, LocalHints provides hints) {
        Box(Modifier.fillMaxSize().trackOnboardingInput()) { content() }
    }
}

@Composable
internal fun HomeOnboarding(
    page: HomePage,
    hasDecks: Boolean,
    enabled: Boolean,
    onEvent: (HomeViewEvent) -> Unit
) {
    val tour = LocalOnboarding.current ?: return
    val state = tour.state.value
    LaunchedEffect(hasDecks) {
        tour.dispatch(OnboardingViewEvent.DecksLoaded(hasDecks))
    }
    LaunchedEffect(page) {
        tour.dispatch(OnboardingViewEvent.PageChanged(page))
    }
    val step = state.step ?: return
    if (!enabled) return
    LaunchedEffect(step) {
        when (step) {
            OnboardingStep.CREATE -> onEvent(HomeViewEvent.PageSelected(HomePage.DECKS))
            OnboardingStep.PRACTICE -> onEvent(HomeViewEvent.PageSelected(HomePage.HOME))
            else -> Unit
        }
    }
    val next = { tour.dispatch(OnboardingViewEvent.Next) }
    val done = { tour.dispatch(OnboardingViewEvent.Done) }
    BackHandler(onBack = done)
    when (val target = step.target) {
        null -> OnboardingDialog(
            state = state,
            animated = tour.animated.value,
            onNext = next,
            onDismiss = done,
            onSettings = {
                done()
                onEvent(HomeViewEvent.OpenAccountMenu)
                onEvent(HomeViewEvent.AccountDestinationSelected(AccountMenuDestination.APP_SETTINGS))
            }
        )
        else -> OnboardingOverlay(target, blockOutside = true, onNext = next)
    }
}
