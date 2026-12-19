package com.slouka.app.ui.views.buttons

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.theme.SloukaTheme

internal val CreationFabShape = RoundedCornerShape(16.dp)
internal val CreationFabListBottomPadding = 88.dp

@Composable
internal fun rememberCreationMotion(active: Boolean, hasAnchor: Boolean): Animatable<Float, AnimationVector1D>? {
    if (!active) return null
    return remember { Animatable(if (hasAnchor) 0f else 1f) }
}

internal fun creationReveal(progress: Float): Float = (progress / 0.22f).coerceIn(0f, 1f)

internal fun Modifier.creationSource(reveal: State<Float>?): Modifier = this.graphicsLayer {
    // Let the real button, including its label, show through the moving surface.
    alpha = 1f - creationReveal(reveal?.value ?: 0f)
}

@Composable
internal fun CreationFab(
    @StringRes label: Int,
    listState: LazyListState,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    reveal: State<Float>? = null
) {
    val expanded by remember(listState) {
        derivedStateOf { !listState.canScrollBackward || !listState.lastScrolledForward }
    }
    val text = stringResource(label)
    val colors = MaterialTheme.colorScheme

    ExtendedFloatingActionButton(
        text = { PrimaryButtonLabel(text, modifier = Modifier.clearAndSetSemantics {}) },
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        onClick = { if (enabled) onClick() },
        expanded = expanded,
        shape = CreationFabShape,
        containerColor = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        modifier = modifier.creationSource(reveal).semantics {
            contentDescription = text
            if (!enabled) disabled()
        }
    )
}

@Preview
@Composable
private fun CreationFabPreview() {
    SloukaTheme {
        CreationFab(R.string.word_card_editor_add, rememberLazyListState(), enabled = true, onClick = {})
    }
}
