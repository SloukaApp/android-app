package com.slouka.app.ui.onboarding

internal enum class OnboardingStep(val target: OnboardingTarget? = null) {
    WELCOME,
    DECKS(OnboardingTarget.DECKS),
    CREATE(OnboardingTarget.CREATE),
    SEARCH(OnboardingTarget.SEARCH),
    HOME(OnboardingTarget.HOME),
    PRACTICE(OnboardingTarget.PRACTICE),
    STREAK(OnboardingTarget.STREAK),
    FINISH
}
