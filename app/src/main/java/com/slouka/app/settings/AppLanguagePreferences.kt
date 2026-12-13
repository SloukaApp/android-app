package com.slouka.app.settings

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import java.util.Locale

internal object AppLanguagePreferences {
    private const val LANGUAGE = "app_language"

    fun get(context: Context): AppLanguage {
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales[0]?.language
        } else {
            this.legacyPreferences(context).getString(LANGUAGE, null)
        }
        return AppLanguage.fromTag(tag)
    }

    fun set(context: Context, language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(language.tag)
        } else {
            this.legacyPreferences(context).edit { putString(LANGUAGE, language.tag) }
        }
    }

    fun localize(context: Context, language: AppLanguage): Context {
        if (language == AppLanguage.SYSTEM) return context
        val configuration = Configuration().apply { setLocale(Locale.forLanguageTag(language.tag)) }
        return context.createConfigurationContext(configuration)
    }

    fun migrate(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val preferences = this.legacyPreferences(context)
        val storedTag = preferences.getString(LANGUAGE, null) ?: return
        val manager = context.getSystemService(LocaleManager::class.java)
        if (manager.applicationLocales.isEmpty) {
            val language = AppLanguage.fromTag(storedTag)
            if (language != AppLanguage.SYSTEM) this.set(context, language)
        }
        preferences.edit { remove(LANGUAGE) }
    }

    private fun legacyPreferences(context: Context) =
        context.getSharedPreferences(AppSettingsPreferencesName, Context.MODE_PRIVATE)
}
