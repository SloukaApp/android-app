package com.slouka.app.ui.screens.home.model

data class HomeViewState(
    val page: HomePage = HomePage.HOME,
    val cardsReturnDeckId: String? = null,
    val search: WordSearchViewState = WordSearchViewState(),
    val dynamicFlameEnabled: Boolean = true,
    val animateFlameChanges: Boolean = true,
    val streak: StreakViewState = StreakViewState(),
    val activitySource: ActivitySource? = null,
    val accountEmail: String? = null,
    val accountMenu: HomeAccountMenuState = HomeAccountMenuState()
) {
    val isActivityOpen: Boolean
        get() = this.activitySource != null
}
