package com.slouka.app.ui.screens.home.parts

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.slouka.app.R
import com.slouka.app.ui.screens.home.model.HomePage

internal enum class HomeNavigationItem(
    val page: HomePage,
    @DrawableRes val outlined: Int,
    @DrawableRes val filled: Int,
    @StringRes val label: Int
) {
    HOME(HomePage.HOME, R.drawable.ic_nav_home_rounded_outline, R.drawable.ic_nav_home_rounded_filled, R.string.home_page_home),
    DECKS(HomePage.DECKS, R.drawable.ic_nav_decks_rounded_outline, R.drawable.ic_nav_decks_rounded_filled, R.string.home_page_decks),
    CARDS(HomePage.CARDS, R.drawable.ic_nav_cards_rounded_outline, R.drawable.ic_nav_cards_rounded_filled, R.string.home_page_cards)
}
