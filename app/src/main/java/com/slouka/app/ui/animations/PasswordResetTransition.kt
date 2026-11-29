package com.slouka.app.ui.animations

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal const val PasswordResetTransitionMillis = 400

@Composable
internal fun SharedTransitionScope.passwordResetBounds(
    visibilityScope: AnimatedVisibilityScope
): Modifier = Modifier.sharedBounds(
    sharedContentState = rememberSharedContentState("password_reset_container"),
    animatedVisibilityScope = visibilityScope,
    enter = fadeIn(tween(PasswordResetTransitionMillis)),
    exit = fadeOut(tween(PasswordResetTransitionMillis)),
    boundsTransform = { _, _ -> tween(PasswordResetTransitionMillis) },
    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
    clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(20.dp))
)
