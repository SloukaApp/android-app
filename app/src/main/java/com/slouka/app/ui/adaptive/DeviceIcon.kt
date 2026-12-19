package com.slouka.app.ui.adaptive

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration

@Composable
internal fun currentDeviceIcon(): ImageVector =
    if (LocalConfiguration.current.smallestScreenWidthDp >= 600) Icons.Rounded.TabletAndroid else Icons.Rounded.PhoneAndroid
