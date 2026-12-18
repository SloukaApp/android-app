package com.slouka.app.settings

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class HintsRepository @Inject constructor(@ApplicationContext context: Context) {
    private val store = AppSettingsPreferences.local(context)

    var enabled: Boolean
        get() = this.store.getBoolean(ENABLED, true)
        set(value) = this.store.edit { putBoolean(ENABLED, value) }

    var seen: Set<String>
        get() = this.store.getStringSet(SEEN, null).orEmpty()
        set(value) = this.store.edit { putStringSet(SEEN, value) }

    private companion object {
        const val ENABLED = "hints_enabled"
        const val SEEN = "seen_hints"
    }
}
