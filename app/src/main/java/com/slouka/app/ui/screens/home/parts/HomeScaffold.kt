package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.adaptive.AppWindowInfo
import com.slouka.app.ui.screens.home.model.HomePage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScaffold(
    window: AppWindowInfo,
    page: HomePage,
    navigationEnabled: Boolean,
    onPageSelected: (HomePage) -> Unit,
    topReveal: Modifier,
    navigationReveal: Modifier,
    title: @Composable () -> Unit,
    leading: @Composable () -> Unit,
    avatar: @Composable () -> Unit,
    search: @Composable (Modifier) -> Unit,
    floatingActionButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit
) {
    val rail = window.useNavigationRail
    val insets = if (rail) Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)) else Modifier
    Row(modifier.fillMaxSize().then(insets)) {
        if (rail) HomeNavigation(window, page, navigationEnabled, onPageSelected, navigationReveal)
        Scaffold(
            modifier = Modifier.weight(1f),
            topBar = {
                val colors = TopAppBarDefaults.topAppBarColors()
                val density = LocalDensity.current
                var leadingWidth by remember { mutableIntStateOf(0) }
                var avatarWidth by remember { mutableIntStateOf(0) }
                Box {
                    Box(Modifier.matchParentSize().then(topReveal).background(colors.containerColor))
                    CenterAlignedTopAppBar(
                        colors = colors.copy(containerColor = Color.Transparent),
                        navigationIcon = { Box(Modifier.onSizeChanged { leadingWidth = it.width }) { leading() } },
                        actions = { Box(Modifier.onSizeChanged { avatarWidth = it.width }) { avatar() } },
                        title = {
                            if (rail) {
                                Row(Modifier.fillMaxWidth().then(topReveal), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.weight(1f).padding(horizontal = 12.dp)) { title() }
                                    Box(Modifier.weight(1.5f).padding(end = 12.dp), contentAlignment = Alignment.CenterEnd) {
                                        search(Modifier.widthIn(max = 560.dp))
                                    }
                                }
                            } else {
                                // Balance the streak and avatar so the title stays at the window center.
                                Box(
                                    Modifier.fillMaxWidth().then(topReveal).padding(
                                        start = with(density) { (avatarWidth - leadingWidth).coerceAtLeast(0).toDp() },
                                        end = with(density) { (leadingWidth - avatarWidth).coerceAtLeast(0).toDp() }
                                    )
                                ) { title() }
                            }
                        }
                    )
                }
            },
            floatingActionButton = floatingActionButton,
            bottomBar = {
                if (!rail) {
                    // The search dialog owns the IME. Keep its return target fixed even in split screen.
                    Column(navigationReveal) {
                        search(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp))
                        HomeNavigation(window, page, navigationEnabled, onPageSelected)
                    }
                }
            },
            content = content
        )
    }
}
