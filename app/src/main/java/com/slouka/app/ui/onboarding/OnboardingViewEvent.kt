package com.slouka.app.ui.onboarding

import com.slouka.app.ui.screens.home.model.HomePage

internal sealed interface OnboardingViewEvent {
    data object Replay : OnboardingViewEvent
    data object Next : OnboardingViewEvent
    data object Done : OnboardingViewEvent
    data object DeckCreated : OnboardingViewEvent
    data object CardSaved : OnboardingViewEvent
    data object SearchClosed : OnboardingViewEvent
    data object PracticeClosed : OnboardingViewEvent
    data class PageChanged(val page: HomePage) : OnboardingViewEvent
    data class DecksLoaded(val hasDecks: Boolean) : OnboardingViewEvent
}
