package com.slouka.app.ui.onboarding

import com.slouka.app.ui.screens.home.model.HomePage

internal data class OnboardingViewState(
    val step: OnboardingStep? = null,
    val replay: Boolean = false,
    val page: HomePage = HomePage.HOME,
    val hasDecks: Boolean = false,
    val createdDeck: Boolean = false,
    val addedCard: Boolean = false,
    val closeSearchPending: Boolean = false
) {
    private fun afterDecks() = if (this.hasDecks && !this.replay) OnboardingStep.SEARCH else OnboardingStep.CREATE

    private fun afterSearch() = if (this.page == HomePage.HOME) OnboardingStep.PRACTICE else OnboardingStep.HOME

    private fun nextStep(): OnboardingStep? = when (this.step) {
        OnboardingStep.WELCOME -> if (this.page == HomePage.DECKS) this.afterDecks() else OnboardingStep.DECKS
        OnboardingStep.DECKS -> this.afterDecks()
        OnboardingStep.CREATE -> OnboardingStep.SEARCH
        OnboardingStep.SEARCH -> this.afterSearch()
        OnboardingStep.HOME -> OnboardingStep.PRACTICE
        OnboardingStep.PRACTICE -> OnboardingStep.STREAK
        OnboardingStep.STREAK -> OnboardingStep.FINISH
        OnboardingStep.FINISH, null -> null
    }

    private fun finish() = OnboardingViewState(page = this.page, hasDecks = this.hasDecks)

    fun reduce(event: OnboardingViewEvent): OnboardingViewState = when (event) {
        OnboardingViewEvent.Replay -> OnboardingViewState(step = OnboardingStep.WELCOME, replay = true, hasDecks = this.hasDecks)
        OnboardingViewEvent.Next -> this.nextStep()?.let { this.copy(step = it) } ?: this.finish()
        OnboardingViewEvent.Done -> this.finish()
        OnboardingViewEvent.DeckCreated -> if (this.step == OnboardingStep.CREATE) {
            this.copy(step = OnboardingStep.SEARCH, createdDeck = true, hasDecks = true)
        } else this
        OnboardingViewEvent.CardSaved -> if (this.step == OnboardingStep.SEARCH) {
            this.copy(step = this.afterSearch(), addedCard = true, closeSearchPending = true)
        } else this
        OnboardingViewEvent.SearchClosed -> this.copy(closeSearchPending = false)
        OnboardingViewEvent.PracticeClosed -> if (this.step == OnboardingStep.PRACTICE) {
            this.copy(step = OnboardingStep.STREAK)
        } else this
        is OnboardingViewEvent.DecksLoaded -> this.copy(hasDecks = event.hasDecks)
        is OnboardingViewEvent.PageChanged -> {
            val next = when {
                this.step == OnboardingStep.DECKS && event.page == HomePage.DECKS -> this.afterDecks()
                this.step == OnboardingStep.HOME && event.page == HomePage.HOME -> OnboardingStep.PRACTICE
                this.step == OnboardingStep.CREATE && event.page != HomePage.DECKS -> OnboardingStep.DECKS
                else -> this.step
            }
            this.copy(page = event.page, step = next)
        }
    }
}
