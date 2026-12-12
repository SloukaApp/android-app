package com.slouka.app.ui.screens.home.model

import com.slouka.app.ui.views.decos.FlameMode

data class HomeViewState(
    val page: HomePage = HomePage.HOME,
    val cardsReturnDeckId: String? = null,
    val search: WordSearchViewState = WordSearchViewState(),
    val flameMode: FlameMode = FlameMode.BURNING,
    val animateFlameChanges: Boolean = true,
    val streak: StreakViewState = StreakViewState(),
    val accountEmail: String? = null,
    val accountMenu: HomeAccountMenuState = HomeAccountMenuState()
)
