package com.slouka.app.settings

import android.content.Context
import androidx.core.content.edit

internal object AppSettingsPreferences {
    const val LANGUAGE = "app_language"
    const val ANIMATIONS_ENABLED = "animations_enabled"
    const val DYNAMIC_FLAME_ENABLED = "dynamic_flame_enabled"
    const val ANIMATE_FLAME_CHANGES = "animate_flame_changes"
    private const val LEGACY_FLAME_MODE = "flame_mode"

    fun local(context: Context) = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    // Only this file is included in cloud backups and device transfers.
    fun appearance(context: Context) = context.getSharedPreferences("appearance_settings", Context.MODE_PRIVATE)

    fun migrate(context: Context) {
        val local = this.local(context)
        val previous = local.all
        val language = previous[LANGUAGE] as? String
        val dynamic = previous[DYNAMIC_FLAME_ENABLED] as? Boolean
            ?: (previous[LEGACY_FLAME_MODE] as? String)?.let { it !in setOf("REST", "BURNING_STATIC") }
        val transitions = previous[ANIMATE_FLAME_CHANGES] as? Boolean
        if (language == null && dynamic == null && transitions == null) return

        val appearance = this.appearance(context)
        appearance.edit {
            if (language != null && !appearance.contains(LANGUAGE)) putString(LANGUAGE, language)
            if (dynamic != null && !appearance.contains(DYNAMIC_FLAME_ENABLED)) {
                putBoolean(DYNAMIC_FLAME_ENABLED, dynamic)
            }
            if (transitions != null && !appearance.contains(ANIMATE_FLAME_CHANGES)) {
                putBoolean(ANIMATE_FLAME_CHANGES, transitions)
            }
        }
        local.edit {
            remove(LANGUAGE)
            remove(DYNAMIC_FLAME_ENABLED)
            remove(ANIMATE_FLAME_CHANGES)
            remove(LEGACY_FLAME_MODE)
        }
    }
}
