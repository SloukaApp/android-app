package com.slouka.app.ui.screens.passwordreset.model

internal enum class PasswordResetPhase {
    EMAIL,
    REQUESTING_CODE,
    CODE_READY,
    CODE,
    RESENDING_CODE,
    RESETTING,
    RESET
}
