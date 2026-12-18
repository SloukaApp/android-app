package com.slouka.app.ui.screens.about.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector

internal data class DiagnosticGroup(
    @StringRes val title: Int,
    val icon: ImageVector,
    val rows: List<Pair<Int, String>>
)
