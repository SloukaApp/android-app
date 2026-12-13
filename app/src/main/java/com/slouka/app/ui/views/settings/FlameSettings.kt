package com.slouka.app.ui.views.settings

import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.slouka.app.R
import com.slouka.app.ui.views.decos.FlameMode

@Composable
internal fun FlameModeSelector(
    flameMode: FlameMode,
    onFlameModeChange: (FlameMode) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    SingleChoiceSegmentedButtonRow(modifier) {
        FlameMode.entries.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == flameMode,
                onClick = { onFlameModeChange(mode) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index, FlameMode.entries.size),
                label = {
                    Text(
                        when (mode) {
                            FlameMode.REST -> stringResource(R.string.app_settings_flame_off)
                            FlameMode.BURNING_STATIC -> stringResource(R.string.app_settings_flame_static)
                            FlameMode.BURNING -> stringResource(R.string.app_settings_flame_dynamic)
                        }
                    )
                }
            )
        }
    }
}
