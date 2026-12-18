package com.slouka.app.ui.screens.account

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

@Composable
internal fun AccountNavigationGuard(blocked: Boolean, onBlockedChange: (Boolean) -> Unit) {
    BackHandler(enabled = blocked) {}
    if (blocked) {
        DisposableEffect(onBlockedChange) {
            onBlockedChange(true)
            onDispose { onBlockedChange(false) }
        }
    }
}
