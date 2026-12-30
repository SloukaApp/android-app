package com.slouka.app.ui.screens.home.model

import com.slouka.app.words.WordSearchMode
import java.util.UUID

sealed interface HomeViewEvent {
    data class PageSelected(val page: HomePage) : HomeViewEvent
    data class DeckOpened(val id: String) : HomeViewEvent
    data class QueryChanged(val query: String) : HomeViewEvent
    data class SearchSubmitted(val query: String) : HomeViewEvent
    data class SearchModeSelected(val mode: WordSearchMode) : HomeViewEvent
    data class SearchResultSelected(val index: Int) : HomeViewEvent
    data class OpenWord(val id: UUID, val title: String) : HomeViewEvent
    data object LoadMoreSearchResults : HomeViewEvent
    data object OpenActivity : HomeViewEvent
    data object DismissActivity : HomeViewEvent
    data class StreakCelebrationFinished(val days: Int) : HomeViewEvent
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
