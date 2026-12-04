package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.decos.FlameMode
import com.slouka.app.ui.views.settings.FlameSettings

@Composable
internal fun HomePageView(
    flameMode: FlameMode,
    animateFlameChanges: Boolean,
    onFlameModeChange: (FlameMode) -> Unit,
    onFlameTransitionsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    practice: @Composable (Boolean) -> Unit = {}
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(Modifier.widthIn(max = 520.dp)) { practice(enabled) }
        FlameSettings(
            flameMode = flameMode,
            animateFlameChanges = animateFlameChanges,
            onFlameModeChange = onFlameModeChange,
            onFlameTransitionsChange = onFlameTransitionsChange,
            enabled = enabled
        )
    }
}

@Preview(name = "Home page", showBackground = true)
@Composable
private fun HomePageViewPreview() {
    SloukaTheme {
        HomePageView(
            flameMode = FlameMode.BURNING,
            animateFlameChanges = true,
            onFlameModeChange = {},
            onFlameTransitionsChange = {}
        )
    }
}
