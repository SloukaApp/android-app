package com.slouka.app.ui.views.decos

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.slouka.app.ui.theme.LocalDynamicAnimations

@Composable
internal fun AnimatedToggleIcon(imageVector: ImageVector, description: String, modifier: Modifier = Modifier) {
    if (!LocalDynamicAnimations.current) {
        Icon(imageVector, contentDescription = description, modifier = modifier)
        return
    }

    AnimatedContent(
        targetState = imageVector,
        modifier = modifier.semantics { contentDescription = description },
        transitionSpec = {
            val enter = fadeIn(tween(130, 50)) + scaleIn(tween(160, 20), initialScale = 0.8f)
            val exit = fadeOut(tween(90)) + scaleOut(tween(110), targetScale = 0.8f)
            enter togetherWith exit
        },
        label = "toggle_icon"
    ) {
        Icon(it, contentDescription = null)
    }
}
