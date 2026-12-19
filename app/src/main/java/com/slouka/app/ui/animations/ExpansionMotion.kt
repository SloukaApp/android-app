package com.slouka.app.ui.animations

import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.Alignment

internal object ExpansionMotion {
    const val ExpandMillis = 220
    const val CollapseMillis = 180

    val enter = expandVertically(tween(ExpandMillis), expandFrom = Alignment.Top) + fadeIn(tween(ExpandMillis))
    val exit = shrinkVertically(tween(CollapseMillis), shrinkTowards = Alignment.Top) + fadeOut(tween(CollapseMillis))
}
