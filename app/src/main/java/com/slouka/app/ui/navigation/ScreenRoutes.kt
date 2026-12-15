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

@Serializable
data object SessionsRoute

@Serializable
data object PasswordChangeRoute

@Serializable
data object TimezoneRoute

@Serializable
data object AppSettingsRoute
