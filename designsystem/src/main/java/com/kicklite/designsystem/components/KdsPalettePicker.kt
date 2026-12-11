@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kicklite.designsystem.tokens.KdsMotion
import com.kicklite.designsystem.tokens.KdsPalette
import com.kicklite.designsystem.tokens.KdsPalettes

/**
 * "Display"-style colour picker: a live preview card on top, a paged row of pie-circle
 * swatches (primary / secondary / accent) and pager dots below.
 */
@Composable
fun KdsPalettePicker(
    selectedId: String,
    darkTheme: Boolean,
    amoled: Boolean,
    onSelect: (KdsPalette) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palettes = KdsPalettes.all
    val perPage = 4
    val pageCount = (palettes.size + perPage - 1) / perPage
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val selected = KdsPalettes.byId(selectedId)
    val previewScheme = remember(selected, darkTheme, amoled) {
        KdsPalettes.scheme(selected, darkTheme, amoled)
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KdsPalettePreview(previewScheme)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            pageSpacing = 8.dp
        ) { page ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (slot in 0 until perPage) {
                    val palette = palettes.getOrNull(page * perPage + slot)
                    if (palette != null) {
                        KdsPaletteSwatch(
                            palette = palette,
                            darkTheme = darkTheme,
                            amoled = amoled,
                            selected = palette.id == selected.id,
                            enabled = enabled,
                            onClick = { onSelect(palette) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Box(Modifier.weight(1f))
                    }
                }
            }
        }
        KdsPagerDots(
            count = pageCount,
            current = pagerState.currentPage,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

/** Mini mock of the app rendered with [scheme] so the user sees the exact result. */
@Composable
private fun KdsPalettePreview(scheme: ColorScheme) {
    val bg by animateColorAsState(scheme.background, KdsMotion.effects(), label = "previewBg")
    Box(
        Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(bg)
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(28.dp))
            .padding(14.dp)
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(scheme.primary))
                Box(Modifier.width(70.dp).height(10.dp).clip(CircleShape).background(scheme.onBackground.copy(alpha = 0.85f)))
                Box(Modifier.weight(1f))
                Box(Modifier.width(34.dp).height(16.dp).clip(CircleShape).background(scheme.error))
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(scheme.surfaceContainerHigh)
                    .padding(12.dp)
            ) {
                Column(Modifier.align(Alignment.BottomStart), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.width(120.dp).height(10.dp).clip(CircleShape).background(scheme.onSurface))
                    Box(Modifier.width(76.dp).height(8.dp).clip(CircleShape).background(scheme.onSurfaceVariant))
                }
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .width(42.dp).height(14.dp)
                        .clip(CircleShape)
                        .background(scheme.tertiary)
                )
            }
            Row(
                Modifier.align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainer)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.width(42.dp).height(16.dp).clip(CircleShape).background(scheme.secondaryContainer))
                Box(Modifier.size(16.dp).clip(CircleShape).background(scheme.surfaceContainerHighest))
                Box(Modifier.size(16.dp).clip(CircleShape).background(scheme.surfaceContainerHighest))
            }
        }
    }
}

@Composable
private fun KdsPaletteSwatch(
    palette: KdsPalette,
    darkTheme: Boolean,
    amoled: Boolean,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = remember(palette, darkTheme, amoled) { KdsPalettes.scheme(palette, darkTheme, amoled) }
    val ringColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        KdsMotion.effects(),
        label = "swatchRing"
    )
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .alpha(if (enabled) 1f else 0.4f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        KdsPressableSurface(
            onClick = { if (enabled) onClick() },
            modifier = Modifier.fillMaxWidth().height(76.dp),
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            pressedScale = 0.94f
        ) {
            Box(
                Modifier.fillMaxSize().border(if (selected) 2.dp else 1.dp, ringColor, shape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.size(44.dp)) {
                    val d = Size(size.width, size.height)
                    drawArc(scheme.primary, 90f, 180f, true, Offset.Zero, d)
                    drawArc(scheme.secondary, 270f, 90f, true, Offset.Zero, d)
                    drawArc(scheme.tertiary, 180f, 90f, true, Offset.Zero, d)
                }
                if (selected) {
                    Box(
                        Modifier.size(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
        Text(
            palette.name,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun KdsPagerDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val active = i == current
            val w by animateDpAsState(if (active) 22.dp else 8.dp, KdsMotion.spatial(), label = "dotW")
            val c by animateColorAsState(
                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                KdsMotion.effects(),
                label = "dotC"
            )
            Box(Modifier.height(8.dp).width(w).clip(CircleShape).background(c))
        }
    }
}
