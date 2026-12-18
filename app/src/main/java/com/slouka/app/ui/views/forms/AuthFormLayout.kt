package com.slouka.app.ui.views.forms

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slouka.app.ui.adaptive.FormMaxWidth
import com.slouka.app.ui.adaptive.actionSpace
import com.slouka.app.ui.adaptive.actionViewport
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.adaptive.compactInputMode
import com.slouka.app.ui.adaptive.currentAppWindowInfo

@Composable
internal fun AuthFormLayout(
    contentPadding: PaddingValues,
    description: String,
    bottomAction: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val layoutDirection = LocalLayoutDirection.current

    val window = currentAppWindowInfo()
    val floating = window.useFloatingActions
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
            .then(modifier)
            .padding(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection),
                bottom = contentPadding.calculateBottomPadding()
            )
            .consumeWindowInsets(contentPadding)
            .imePadding()
            .centeredWidth(FormMaxWidth),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = { if (!compactInputMode()) bottomAction() }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize()
                .actionViewport(padding, floating)
                .authFormAlignment()
                .verticalScroll(rememberScrollState())
                .padding(bottom = padding.actionSpace(floating))
        ) {
            if (!window.useAuthPanes) Text(
                text = description,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
            content()
        }
    }
}

@Composable
internal fun Modifier.authFormAlignment(): Modifier {
    val window = currentAppWindowInfo()
    return if (window.useAuthPanes && !window.compactHeight) this.wrapContentHeight() else this
}
