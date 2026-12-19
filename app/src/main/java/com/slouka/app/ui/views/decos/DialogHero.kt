package com.slouka.app.ui.views.decos

internal enum class DialogHero(val destructive: Boolean = false) {
    DELETE(destructive = true),
    SIGN_OUT,
    DEVICES(destructive = true),
    FINISH,
    COPY,
    LANGUAGE,
    EDIT
}
