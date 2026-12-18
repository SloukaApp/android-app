package com.slouka.app.ui.adaptive

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.flow.collectLatest

@Composable
internal fun Modifier.keepFieldVisible(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    if (focused && currentAppWindowInfo().compactHeight) {
        LaunchedEffect(ime, density) {
            snapshotFlow { ime.getBottom(density) }.collectLatest { bottom ->
                if (bottom > 0) {
                    // The compact header and keyboard change the scroll viewport in the same frame.
                    withFrameNanos { }
                    requester.bringIntoView()
                }
            }
        }
    }
    return this.bringIntoViewRequester(requester).onFocusChanged { focused = it.hasFocus }
}
