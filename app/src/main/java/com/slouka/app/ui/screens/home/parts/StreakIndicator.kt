package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.views.decos.AnimatedFlame
import com.slouka.app.ui.views.decos.FlameMode
import com.slouka.app.ui.views.decos.FlameWarmTipColor

@Composable
internal fun StreakIndicator(
    days: Int,
    mode: FlameMode,
    modifier: Modifier = Modifier,
    labelModifier: Modifier = Modifier,
    animateStateChanges: Boolean = false,
    ignite: Boolean = false
) {
    val description = pluralStringResource(R.plurals.streak_days, days, days)
    val burning = mode != FlameMode.REST
    val color by animateColorAsState(
        targetValue = if (burning) FlameWarmTipColor else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(if (burning) 220 else 480),
        label = "streak_label_color"
    )
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        AnimatedFlame(mode, Modifier.size(24.dp), animateStateChanges, ignite)
        Text(text = days.toString(), color = color, modifier = labelModifier, style = MaterialTheme.typography.labelLarge)
    }
}
