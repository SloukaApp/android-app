package com.slouka.app.ui.screens.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.views.decos.AnimatedFlame
import com.slouka.app.ui.views.decos.FlameMode

@Composable
internal fun ActivityCalendarCover(year: Int, loading: Boolean) {
    val colors = MaterialTheme.colorScheme
    val ink = colors.onSurface
    Box(Modifier.fillMaxSize().padding(start = 20.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .border(1.dp, ink.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            AnimatedFlame(
                mode = FlameMode.BURNING_STATIC,
                modifier = Modifier
                    .size(76.dp)
                    .background(colors.surface, CircleShape)
                    .border(2.dp, ink.copy(alpha = 0.45f), CircleShape)
                    .padding(14.dp)
            )
            Text(
                stringResource(R.string.activity_title),
                color = ink,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val rule = Modifier.width(32.dp).height(1.dp).background(ink.copy(alpha = 0.5f))
                Box(rule)
                Text(year.toString(), color = ink, style = MaterialTheme.typography.titleMedium)
                Box(rule)
            }
        }
        Box(
            Modifier.align(Alignment.CenterEnd).padding(end = 24.dp)
                .fillMaxHeight().width(9.dp).shadow(2.dp).background(lerp(colors.surfaceContainer, colors.primary, 0.32f))
        )
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.BottomCenter).padding(28.dp).size(18.dp),
                color = ink, strokeWidth = 2.dp
            )
        }
    }
}
