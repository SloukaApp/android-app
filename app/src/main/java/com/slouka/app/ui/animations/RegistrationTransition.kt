package com.slouka.app.ui.animations

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

internal const val RegistrationTransitionMillis = 500

@Composable
internal fun SharedTransitionScope.registrationBounds(
    visibilityScope: AnimatedVisibilityScope,
    shape: RoundedCornerShape,
    resizeMode: SharedTransitionScope.ResizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
): Modifier = Modifier.sharedBounds(
    sharedContentState = rememberSharedContentState("register_container"),
    animatedVisibilityScope = visibilityScope,
    enter = fadeIn(tween(RegistrationTransitionMillis)),
    exit = fadeOut(tween(RegistrationTransitionMillis)),
    boundsTransform = { _, _ -> tween(RegistrationTransitionMillis) },
    resizeMode = resizeMode,
    clipInOverlayDuringTransition = OverlayClip(shape)
)
