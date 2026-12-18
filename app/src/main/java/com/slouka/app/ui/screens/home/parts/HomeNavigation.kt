package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.adaptive.AppWindowInfo
import com.slouka.app.ui.onboarding.OnboardingTarget
import com.slouka.app.ui.onboarding.onboardingTarget
import com.slouka.app.ui.screens.home.model.HomePage
import com.slouka.app.ui.theme.selectionLabel
import com.slouka.app.ui.views.bars.AnimatedNavigationIcon

@Composable
internal fun HomeNavigation(
    window: AppWindowInfo,
    page: HomePage,
    enabled: Boolean,
    onSelected: (HomePage) -> Unit,
    modifier: Modifier = Modifier
) {
    if (window.useNavigationRail) {
        NavigationRail(modifier = modifier) {
            Column(
                modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState())
                    .padding(top = if (window.compactHeight) 0.dp else 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, if (window.compactHeight) Alignment.CenterVertically else Alignment.Top)
            ) {
                HomeNavigationItem.entries.forEach { item ->
                    if (window.useDeckPanes && item.page == HomePage.CARDS) return@forEach
                    val selected = page == item.page
                    val label = stringResource(item.label)
                    NavigationRailItem(
                        selected = selected,
                        onClick = { onSelected(item.page) },
                        enabled = enabled,
                        modifier = Modifier.pageTarget(item.page).then(
                            if (window.compactHeight) Modifier.semantics { contentDescription = label } else Modifier
                        ),
                        icon = { AnimatedNavigationIcon(item.outlined, item.filled, selected) },
                        label = if (window.compactHeight) null else { { NavigationLabel(label, selected) } }
                    )
                }
            }
        }
    } else {
        NavigationBar(modifier = modifier) {
            HomeNavigationItem.entries.forEach { item ->
                val selected = page == item.page
                NavigationBarItem(
                    modifier = Modifier.pageTarget(item.page),
                    selected = selected,
                    onClick = { onSelected(item.page) },
                    enabled = enabled,
                    icon = { AnimatedNavigationIcon(item.outlined, item.filled, selected) },
                    label = { NavigationLabel(stringResource(item.label), selected) }
                )
            }
        }
    }
}

@Composable
private fun Modifier.pageTarget(page: HomePage): Modifier = when (page) {
    HomePage.HOME -> this.onboardingTarget(OnboardingTarget.HOME)
    HomePage.DECKS -> this.onboardingTarget(OnboardingTarget.DECKS)
    else -> this
}

@Composable
private fun NavigationLabel(label: String, selected: Boolean) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.selectionLabel(selected),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
