package com.slouka.app.settings

enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    BELARUSIAN("be"),
    ENGLISH("en");

    companion object {
        internal fun fromTag(tag: String?): AppLanguage = entries.firstOrNull { it.tag == tag } ?: SYSTEM
    }
}
