package com.slouka.app.settings

import android.content.Context
import androidx.core.content.edit
import com.slouka.app.ui.views.decos.FlameMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal const val AppSettingsPreferencesName = "app_settings"

@Singleton
class AppSettingsRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val prefs = context.getSharedPreferences(AppSettingsPreferencesName, Context.MODE_PRIVATE)
    private val mSettings = MutableStateFlow(
        AppSettings(
            flameMode = FlameMode.entries.firstOrNull { it.name == prefs.getString(FLAME_MODE, null) }
                ?: FlameMode.BURNING,
            animateFlameChanges = prefs.getBoolean(ANIMATE_FLAME_CHANGES, true),
            language = AppLanguagePreferences.get(context)
        )
    )
    val settings = this.mSettings.asStateFlow()
    internal val lastCardDeckId: String?
        get() = this.prefs.getString(LAST_CARD_DECK_ID, null)

    internal fun rememberCardDeck(id: String) {
        this.prefs.edit { putString(LAST_CARD_DECK_ID, id) }
    }

    internal fun forgetCardDeck(id: String) {
        if (this.lastCardDeckId == id) this.prefs.edit { remove(LAST_CARD_DECK_ID) }
    }

    fun setFlameMode(mode: FlameMode) {
        this.prefs.edit { putString(FLAME_MODE, mode.name) }
        this.mSettings.update { it.copy(flameMode = mode) }
    }

    fun setAnimateFlameChanges(enabled: Boolean) {
        this.prefs.edit { putBoolean(ANIMATE_FLAME_CHANGES, enabled) }
        this.mSettings.update { it.copy(animateFlameChanges = enabled) }
    }

    fun setLanguage(language: AppLanguage) {
        if (AppLanguagePreferences.get(this.context) != language) AppLanguagePreferences.set(this.context, language)
        this.mSettings.update { it.copy(language = language) }
    }

    internal fun refreshLanguage() {
        val language = AppLanguagePreferences.get(this.context)
        this.mSettings.update { it.copy(language = language) }
    }

    private companion object {
        const val FLAME_MODE = "flame_mode"
        const val ANIMATE_FLAME_CHANGES = "animate_flame_changes"
        const val LAST_CARD_DECK_ID = "last_card_deck_id"
    }
}
