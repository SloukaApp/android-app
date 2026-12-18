package com.slouka.app.ui.screens.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.navigation.SessionsRoute
import com.slouka.app.ui.screens.sessions.SessionsScreen
import com.slouka.app.ui.screens.sessions.model.SessionsViewState
import com.slouka.app.ui.theme.SloukaTheme

private const val SectionListFraction = 0.38f

@Composable
internal fun AccountPanes(
    expanded: Boolean,
    sections: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val insets = if (expanded) Modifier
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        .centeredWidth(1120.dp)
    else Modifier

    // Keep the same host and list when a window changes between stacked and side-by-side layouts.
    Box(Modifier.fillMaxSize().then(insets)) {
        Box(Modifier.fillMaxWidth(if (expanded) SectionListFraction else 1f)) {
            sections()
            if (expanded) VerticalDivider(Modifier.align(Alignment.CenterEnd).padding(vertical = 16.dp))
        }
        Box(
            Modifier.align(Alignment.TopEnd)
                .fillMaxWidth(if (expanded) 1f - SectionListFraction else 1f)
                .clipToBounds()
        ) {
            content()
        }
    }
}

@Preview(name = "Landscape", widthDp = 800, heightDp = 360, showBackground = true)
@Preview(name = "Tablet", widthDp = 1100, heightDp = 680, showBackground = true)
@Composable
private fun AccountPanesPreview() {
    SloukaTheme {
        AccountPanes(expanded = true, sections = {
            AccountScreen(
                email = stringResource(R.string.preview_account_email),
                onBack = {},
                onSessionsClick = {},
                onPasswordChangeClick = {},
                onTimezoneClick = {},
                selectedSection = SessionsRoute
            )
        }) {
            SessionsScreen(
                state = SessionsViewState(isLoading = false),
                event = {},
                onBack = null,
                snackbarHostState = remember { SnackbarHostState() }
            )
        }
    }
}
