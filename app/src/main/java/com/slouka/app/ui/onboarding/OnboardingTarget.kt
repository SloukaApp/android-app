package com.slouka.app.ui.onboarding

import androidx.annotation.StringRes
import com.slouka.app.R

internal enum class OnboardingTarget(
    val chapter: Int,
    @StringRes val title: Int,
    @StringRes val description: Int
) {
    DECKS(0, R.string.tour_decks, R.string.tour_decks_body),
    CREATE(0, R.string.tour_create, R.string.tour_create_body),
    NAME(0, R.string.tour_name, R.string.tour_name_body),
    SAVE_DECK(0, R.string.tour_save_deck, R.string.tour_save_deck_body),
    SEARCH(1, R.string.tour_search, R.string.tour_search_body),
    ADD(2, R.string.tour_add, R.string.tour_add_body),
    PICK(2, R.string.tour_pick, R.string.tour_pick_body),
    SAVE_CARD(2, R.string.tour_save_card, R.string.tour_save_card_body),
    HOME(3, R.string.tour_home, R.string.tour_home_body),
    PRACTICE(3, R.string.tour_practice, R.string.tour_practice_body),
    RATE(3, R.string.tour_rate, R.string.tour_rate_body),
    ANSWER(3, R.string.tour_answer, R.string.tour_answer_body),
    STREAK(4, R.string.tour_streak, R.string.tour_streak_body)
}
