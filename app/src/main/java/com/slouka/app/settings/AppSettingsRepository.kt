package com.slouka.app.settings

import android.content.Context
import androidx.core.content.edit
import com.slouka.app.settings.AppSettingsPreferences.ANIMATE_FLAME_CHANGES
import com.slouka.app.settings.AppSettingsPreferences.ANIMATIONS_ENABLED
import com.slouka.app.settings.AppSettingsPreferences.DYNAMIC_FLAME_ENABLED
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Singleton
class AppSettingsRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val local = AppSettingsPreferences.local(context)
    private val appearance = AppSettingsPreferences.appearance(context)
    private val mSettings = MutableStateFlow(
        AppSettings(
            animationsEnabled = appearance.getBoolean(ANIMATIONS_ENABLED, true),
            dynamicFlameEnabled = appearance.getBoolean(DYNAMIC_FLAME_ENABLED, true),
            animateFlameChanges = appearance.getBoolean(ANIMATE_FLAME_CHANGES, true),
            language = AppLanguagePreferences.get(context)
        )
    )
    val settings = this.mSettings.asStateFlow()
    internal val lastCardDeckId: String?
        get() = this.local.getString(LAST_CARD_DECK_ID, null)
    internal val timezoneSortKey: String?
        get() = this.local.getString(TIMEZONE_SORT, null)

    internal fun rememberTimezoneSort(key: String) {
        this.local.edit { putString(TIMEZONE_SORT, key) }
    }

    internal fun rememberCardDeck(id: String) {
        this.local.edit { putString(LAST_CARD_DECK_ID, id) }
    }

    internal fun forgetCardDeck(id: String) {
        if (this.lastCardDeckId == id) this.local.edit { remove(LAST_CARD_DECK_ID) }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        this.appearance.edit { putBoolean(ANIMATIONS_ENABLED, enabled) }
        this.mSettings.update { it.copy(animationsEnabled = enabled) }
    }

    fun setDynamicFlameEnabled(enabled: Boolean) {
        this.appearance.edit { putBoolean(DYNAMIC_FLAME_ENABLED, enabled) }
        this.mSettings.update { it.copy(dynamicFlameEnabled = enabled) }
    }

    fun setAnimateFlameChanges(enabled: Boolean) {
        this.appearance.edit { putBoolean(ANIMATE_FLAME_CHANGES, enabled) }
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
        const val LAST_CARD_DECK_ID = "last_card_deck_id"
        const val TIMEZONE_SORT = "timezone_sort"
    }
}
