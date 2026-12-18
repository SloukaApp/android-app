package com.slouka.app.ui.hints

import androidx.annotation.StringRes
import com.slouka.app.R

internal enum class FeatureHint(@StringRes val text: Int) {
    DECK_MENU(R.string.hint_deck_menu),
    CARD_MENU(R.string.hint_card_menu),
    SEARCH_SWIPE(R.string.hint_search_swipe),
    SEARCH_COMPLETION(R.string.hint_search_completion),
    CARD_PROGRESS(R.string.hint_card_progress),
    CALENDAR_SWIPE(R.string.hint_calendar_swipe),
    DECK_LINK(R.string.hint_deck_link),
    FINISH_PRACTICE(R.string.hint_finish_practice),
    SESSION_SWIPE(R.string.sessions_swipe_hint)
}
