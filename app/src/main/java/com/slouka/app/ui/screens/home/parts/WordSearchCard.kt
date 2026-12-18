package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.slouka.app.R
import com.slouka.app.ui.hints.FeatureHint
import com.slouka.app.ui.hints.HintAnchor
import com.slouka.app.ui.onboarding.OnboardingTarget
import com.slouka.app.ui.onboarding.onboardingTarget
import com.slouka.app.ui.views.cards.WordCard
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.cards.wordCardAnchor
import com.slouka.app.words.WordSearchResult

@Composable
internal fun WordSearchCard(
    result: WordSearchResult,
    maxHeight: Dp,
    onAdd: ((WordCardAnchor?) -> Unit)?,
    modifier: Modifier = Modifier,
    showSwipeHint: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val container = lerp(colors.surfaceContainerHigh, colors.onSurface, 0.16f)
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(modifier) {
        WordCard(
            title = result.title,
            meanings = result.meanings,
            maxHeight = maxHeight,
            modifier = Modifier.onGloballyPositioned { coordinates = it },
            forms = result.forms,
            source = result.dictionaryName,
            containerColor = container
        ) {
            FilledTonalIconButton(
                onClick = { onAdd?.invoke(coordinates?.wordCardAnchor(container)) },
                enabled = onAdd != null,
                modifier = if (onAdd != null) Modifier.onboardingTarget(OnboardingTarget.ADD) else Modifier,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer
                )
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.home_search_add_word))
            }
        }
        if (showSwipeHint) HintAnchor(FeatureHint.SEARCH_SWIPE, above = true)
    }
}
