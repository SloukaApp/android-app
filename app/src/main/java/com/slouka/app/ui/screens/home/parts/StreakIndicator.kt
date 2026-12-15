package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.theme.emphasized
import com.slouka.app.ui.theme.tabular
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
    ignite: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val description = pluralStringResource(R.plurals.streak_days, days, days)
    val burning = mode != FlameMode.REST
    val color by animateColorAsState(
        targetValue = if (burning) FlameWarmTipColor else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(if (burning) 220 else 480),
        label = "streak_label_color"
    )
    val labelScale = remember { Animatable(1f) }
    var previousDays by remember { mutableIntStateOf(days) }
    LaunchedEffect(days) {
        if (days != previousDays) {
            previousDays = days
            labelScale.animateTo(1.14f, tween(130, easing = FastOutSlowInEasing))
            labelScale.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
        }
    }

    Row(
        modifier = modifier.then(
            if (onClick == null) Modifier
            else Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.activity_title), onClick = onClick)
        ).clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        AnimatedFlame(mode, Modifier.size(24.dp), animateStateChanges, ignite)
        Text(
            text = days.toString(),
            color = color,
            modifier = labelModifier.graphicsLayer {
                scaleX = labelScale.value
                scaleY = labelScale.value
            },
            style = MaterialTheme.typography.labelLarge.tabular.emphasized
        )
    }
}
