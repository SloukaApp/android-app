package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.views.fadeScrollEdges
import com.slouka.app.words.WordSearchResult

@Composable
internal fun WordSearchCard(result: WordSearchResult, maxHeight: Dp, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    var expanded by rememberSaveable { mutableStateOf(false) }
    val meaningsScroll = rememberScrollState()
    val moreCount = result.meanings.size - 1
    LaunchedEffect(expanded) {
        if (!expanded) meaningsScroll.scrollTo(0)
    }

    Surface(
        modifier = modifier.fillMaxWidth().heightIn(max = maxHeight),
        shape = WordSearchCardShape,
        color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer
    ) {
        Column(
            modifier = Modifier.padding(start = 28.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        result.title,
                        style = typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    result.forms?.let {
                        Text(it, style = typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                FilledTonalIconButton(
                    onClick = onAdd,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.home_search_add_word))
                }
            }
            if (result.meanings.isNotEmpty()) {
                Box(
                    Modifier.fillMaxWidth().weight(1f, fill = false)
                        .fadeScrollEdges(meaningsScroll, colors.secondaryContainer)
                        .verticalScroll(meaningsScroll)
                ) {
                    WordSearchMeanings(result.meanings, expanded)
                }
            }
            if (moreCount > 0) {
                TextButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null
                    )
                    Text(
                        if (expanded) stringResource(R.string.home_search_hide_meanings)
                        else pluralStringResource(R.plurals.home_search_show_more_meanings, moreCount, moreCount)
                    )
                }
            }
            Text(
                result.dictionaryName,
                style = typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WordSearchMeanings(meanings: List<String>, expanded: Boolean) {
    val typography = MaterialTheme.typography
    if (meanings.size < 2) {
        meanings.firstOrNull()?.let { Text(it, style = typography.bodyLarge) }
        return
    }

    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberedMeaning(number = 1, meaning = meanings.first())
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                meanings.drop(1).forEachIndexed { index, meaning ->
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 36.dp),
                        color = colors.onSecondaryContainer.copy(alpha = 0.16f)
                    )
                    NumberedMeaning(number = index + 2, meaning = meaning)
                }
            }
        }
    }
}

@Composable
private fun NumberedMeaning(number: Int, meaning: String) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val numberColor = lerp(colors.secondaryContainer, colors.onSecondaryContainer, 0.14f)
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(shape = CircleShape, color = numberColor, contentColor = colors.onSecondaryContainer) {
            Text(
                stringResource(R.string.home_search_meaning_number, number),
                style = typography.labelMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 26.dp).padding(horizontal = 5.dp, vertical = 3.dp)
            )
        }
        Text(meaning, style = typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}

private val WordSearchCardShape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val card = Path().apply {
            addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(24.dp.toPx())))
        }
        val inset = 18.dp.toPx()
        val x = if (layoutDirection == LayoutDirection.Ltr) inset else size.width - inset
        val hole = Path().apply {
            addOval(Rect(center = Offset(x, 20.dp.toPx()), radius = 4.dp.toPx()))
        }
        Outline.Generic(Path.combine(PathOperation.Difference, card, hole))
    }
}
