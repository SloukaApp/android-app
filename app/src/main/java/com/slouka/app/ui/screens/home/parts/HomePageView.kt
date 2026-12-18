package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.adaptive.currentAppWindowInfo

@Composable
internal fun HomePageView(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    practice: @Composable (Boolean) -> Unit = {},
    activity: @Composable (Boolean) -> Unit = {}
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!currentAppWindowInfo().wide) {
            Column(Modifier.widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                practice(enabled)
                Box(Modifier.heightIn(min = 240.dp).height(IntrinsicSize.Min)) { activity(enabled) }
            }
        } else {
            Row(
                modifier = Modifier.widthIn(max = 1056.dp).height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(Modifier.weight(1f)) { practice(enabled) }
                Box(Modifier.weight(1f)) { activity(enabled) }
            }
        }
    }
}
