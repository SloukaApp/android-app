package com.slouka.app.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object LoginRoute

@Serializable
data object RegisterRoute

@Serializable
data object PasswordResetRoute

@Serializable
data object HomeRoute

@Serializable
data class DeckCardsRoute(val deckId: String, val deckName: String)

@Serializable
internal data class SharedDeckRoute(val deckId: String)

@Serializable
data object AccountRoute

sealed interface AccountSectionRoute

@Serializable
data object SessionsRoute : AccountSectionRoute

@Serializable
data object PasswordChangeRoute : AccountSectionRoute

@Serializable
data object TimezoneRoute : AccountSectionRoute

@Serializable
data object AppSettingsRoute

internal sealed interface AppSettingsSectionRoute : AccountSectionRoute

@Serializable
internal data object GeneralSettingsRoute : AppSettingsSectionRoute

@Serializable
internal data object AnimationSettingsRoute : AppSettingsSectionRoute

@Serializable
internal data object TipsSettingsRoute : AppSettingsSectionRoute

@Serializable
internal data object AboutRoute : AppSettingsSectionRoute
