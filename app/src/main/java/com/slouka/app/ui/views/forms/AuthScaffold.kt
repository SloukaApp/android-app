package com.slouka.app.ui.views.forms

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.animations.authPanel
import com.slouka.app.ui.views.bars.progressTopBarScroll

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SharedTransitionScope.AuthScaffold(
    modifier: Modifier = Modifier,
    panelProgress: State<Float>? = null,
    containerColor: Color = MaterialTheme.colorScheme.background,
    snackbarHost: @Composable () -> Unit,
    header: @Composable (Modifier, TopAppBarScrollBehavior) -> Unit,
    content: @Composable (PaddingValues, Modifier) -> Unit
) {
    val split = currentAppWindowInfo().useAuthPanes
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val headerMotion = authPanel(panelProgress, leading = true, horizontal = split)
    val formMotion = authPanel(panelProgress, leading = false, horizontal = split)
    val insets = ScaffoldDefaults.contentWindowInsets

    Row(modifier.fillMaxSize().progressTopBarScroll(scrollBehavior)) {
        if (split) {
            Box(Modifier.weight(0.4f)) {
                header(headerMotion.fillMaxSize(), scrollBehavior)
            }
        }
        Scaffold(
            modifier = Modifier.weight(0.6f).then(if (split) formMotion.clipToBounds() else Modifier),
            containerColor = containerColor,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = if (split) insets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End) else insets,
            snackbarHost = snackbarHost,
            topBar = { if (!split) header(headerMotion, scrollBehavior) }
        ) { padding ->
            // In portrait only the area below the collapsing app bar moves with the form.
            content(padding, if (split) Modifier else formMotion)
        }
    }
}
