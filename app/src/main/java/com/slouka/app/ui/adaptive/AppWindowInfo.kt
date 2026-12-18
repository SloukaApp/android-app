package com.slouka.app.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass

internal data class AppWindowInfo(val sizeClass: WindowSizeClass) {
    val wide: Boolean
        get() = this.sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

    val useNavigationRail: Boolean
        get() = this.wide

    val useDeckPanes: Boolean
        get() = this.wide

    val useAuthPanes: Boolean
        get() = this.wide

    val useAccountPanes: Boolean
        get() = this.wide

    val usePracticePanes: Boolean
        get() = this.wide

    val deckCreation: DeckCreationPlacement
        get() = when {
            !this.useDeckPanes -> DeckCreationPlacement.FAB
            this.compactHeight -> DeckCreationPlacement.LIST
            else -> DeckCreationPlacement.HEADER
        }

    val useFloatingActions: Boolean
        get() = this.wide

    val useFloatingDialogs: Boolean
        get() = this.wide && !this.compactHeight

    val useFloatingEditorActions: Boolean
        get() = this.useFloatingActions && !this.useFloatingDialogs

    val compactHeight: Boolean
        get() = !this.sizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)

    companion object {
        fun fromSize(widthDp: Float, heightDp: Float): AppWindowInfo =
            AppWindowInfo(WindowSizeClass.BREAKPOINTS_V2.computeWindowSizeClass(widthDp, heightDp))
    }
}

@Composable
internal fun currentAppWindowInfo(): AppWindowInfo {
    val size = LocalWindowInfo.current.containerDpSize
    return remember(size) { AppWindowInfo.fromSize(size.width.value, size.height.value) }
}
