package com.slouka.app.ui.theme

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

internal val TextStyle.headword: TextStyle
    get() = this.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)

internal val TextStyle.dictionaryCaption: TextStyle
    get() = this.copy(
        fontFamily = FontFamily.Serif,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp
    )

internal val TextStyle.emphasized: TextStyle
    get() = this.copy(fontWeight = FontWeight.Bold)

internal val TextStyle.tabular: TextStyle
    get() = this.copy(fontFeatureSettings = "tnum")

@Composable
internal fun TextStyle.selectionLabel(selected: Boolean): TextStyle {
    val weight by animateIntAsState(
        targetValue = if (selected) FontWeight.Bold.weight else (this.fontWeight ?: FontWeight.Medium).weight,
        animationSpec = tween(180),
        label = "selection_weight"
    )
    return this.copy(fontWeight = FontWeight(weight))
}

val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
)
