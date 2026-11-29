package com.slouka.app.ui.screens.home.model

import com.slouka.app.ui.views.decos.FlameMode

sealed interface HomeViewEvent {
    data class PageSelected(val page: HomePage) : HomeViewEvent
    data class DeckOpened(val id: String) : HomeViewEvent
    data class QueryChanged(val query: String) : HomeViewEvent
    data class SearchSubmitted(val query: String) : HomeViewEvent
    data class SearchResultSelected(val index: Int) : HomeViewEvent
    data object LoadMoreSearchResults : HomeViewEvent
    data class FlameModeChanged(val mode: FlameMode) : HomeViewEvent
    data class FlameTransitionsChanged(val enabled: Boolean) : HomeViewEvent
    data object OpenAccountMenu : HomeViewEvent
    data object DismissAccountMenu : HomeViewEvent
    data class AccountDestinationSelected(val destination: AccountMenuDestination) : HomeViewEvent
    data object AccountDestinationDismissed : HomeViewEvent
    data object LogoutClicked : HomeViewEvent
    data object LogoutConfirmationDismissed : HomeViewEvent
    data object LogoutConfirmed : HomeViewEvent
    data object LogoutArrowFinished : HomeViewEvent
    data object LogoutMenuClosed : HomeViewEvent
}
