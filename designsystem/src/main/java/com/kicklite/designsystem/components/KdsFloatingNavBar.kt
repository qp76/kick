package com.kicklite.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.animation.core.spring
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.border
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.shadow
import com.kicklite.designsystem.tokens.KdsMotion

/** 0f = solid surfaces, 1f = strongest frosted-glass look. Provided once at the app root. */
val LocalGlassStrength = androidx.compose.runtime.compositionLocalOf { 0f }

/** When true, Kds buttons, cards and rows render as iOS-26 style liquid glass. Set from Settings. */
val LocalLiquidGlass = androidx.compose.runtime.compositionLocalOf { false }

/** Surface colour that turns translucent as glass strength grows (the theme colour is kept). */
@Composable
fun glassColor(base: Color, minAlpha: Float = 0.55f): Color {
    val g = LocalGlassStrength.current
    return base.copy(alpha = 1f - (1f - minAlpha) * g)
}

/**
 * iOS-26 style "liquid glass" surface: translucent theme-coloured body, a soft top-to-bottom light
 * gradient, a bright specular rim and a slow sweeping reflection.
 */
@Composable
fun Modifier.liquidGlass(
    shape: androidx.compose.ui.graphics.Shape,
    tint: Color,
    shimmer: Float = 0f,
    elevated: Boolean = true,
    alpha: Float? = null,
    lens: Boolean = false
): Modifier {
    val cfg = LocalGlassConfig.current
    val light = LocalGlassLight.current
    val backdrop = rememberLensBackdrop(lens)
    val bg = MaterialTheme.colorScheme.background
    val body = if (alpha != null) tint.copy(alpha = alpha) else glassColor(tint, 0.42f)
    val lx = light.x
    val ly = light.y
    val rim = remember(lx, ly, cfg.highlight) { lobeRimBrush(lx, ly, cfg.highlight) }
    val shadowed = this.then(
        if (elevated) Modifier.shadow(18.dp, shape, ambientColor = Color.Black, spotColor = Color.Black) else Modifier
    )
    if (backdrop != null) {
        return shadowed
            .clip(shape)
            .lensGlassBody(backdrop, shape, tint, bg)
            .border(1.dp, rim, shape)
    }
    return shadowed
        .clip(shape)
        .background(body)
        .drawBehind {
            // vertical light: bright at the top, clear in the middle, faint bounce at the bottom
            drawRect(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.22f * cfg.highlight + 0.04f),
                    0.5f to Color.Transparent,
                    1f to Color.White.copy(alpha = 0.07f)
                )
            )
            // sweeping reflection
            val w = size.width
            val bandW = w * 0.28f
            val x = -bandW + (w + bandW * 2f) * shimmer
            drawRect(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    0f to Color.Transparent, 0.5f to Color.White.copy(alpha = 0.16f), 1f to Color.Transparent,
                    startX = x, endX = x + bandW
                )
            )
        }
        .border(1.2.dp, rim, shape)
}

/** Two-lobe rim light (facing the light + the inner wall opposite it), like the lens shader's specular. */
private fun lobeRimBrush(lx: Float, ly: Float, strength: Float): androidx.compose.ui.graphics.Brush {
    val light = Math.atan2(ly.toDouble(), lx.toDouble())
    val steps = 24
    val stops = Array(steps + 1) { i ->
        val f = i / steps.toFloat()
        val ang = f * 2.0 * Math.PI
        val c = Math.cos(ang - light)
        val lobe = Math.pow(Math.max(Math.abs(c), 0.0), 4.5)
        val a = (0.06 + 0.78 * strength * lobe).toFloat().coerceIn(0f, 1f)
        f to Color.White.copy(alpha = a)
    }
    return androidx.compose.ui.graphics.Brush.sweepGradient(*stops)
}

/**
 * Floating liquid-glass navigation: a main pill with icon + label tabs and a separate round search
 * button. Hold the pill and slide to glide the highlight; release to open. Colours follow the theme.
 */
@Composable
fun KdsFloatingNavBar(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
    showSearch: Boolean = true,
    showFollowing: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val items = remember(showFollowing) {
        listOfNotNull(
            NavItem("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
            NavItem("following", "Following", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder).takeIf { showFollowing },
            NavItem("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }
    val scheme = MaterialTheme.colorScheme
    val selectedIndex = items.indexOfFirst { it.route == selectedTab }
    var hovered by remember { mutableStateOf<Int?>(null) }
    val pill = RoundedCornerShape(40.dp)
    val sweep by androidx.compose.animation.core.rememberInfiniteTransition(label = "glass").animateFloat(
        0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(tween(5200, easing = androidx.compose.animation.core.LinearEasing)),
        label = "sweep"
    )
    val searchSelected = selectedTab == "search"

    Row(
        modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .height(74.dp)
                .liquidGlass(pill, scheme.surfaceContainerHigh, sweep, lens = true)
                .padding(7.dp)
                .pointerInput(items.size, hapticsEnabled) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun indexAt(x: Float) = (x / size.width * items.size).toInt().coerceIn(0, items.size - 1)
                        hovered = indexAt(down.position.x)
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            val idx = indexAt(change.position.x)
                            if (idx != hovered) {
                                hovered = idx
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            change.consume()
                        } while (change.pressed)
                        val target = hovered
                        hovered = null
                        if (target != null) onTabSelected(items[target].route)
                    }
                }
        ) {
            val cell = maxWidth / items.size
            val shown = hovered ?: selectedIndex
            val hlAlpha by animateFloatAsState(if (shown >= 0) 1f else 0f, tween(200), label = "hl-a")
            val x by animateDpAsState(cell * shown.coerceAtLeast(0), spring(dampingRatio = 0.72f, stiffness = 420f), label = "hl-x")
            val grow by animateFloatAsState(if (hovered != null) 1.06f else 1f, spring(0.6f, 500f), label = "hl-grow")
            val hlShape = RoundedCornerShape(32.dp)
            Box(
                Modifier
                    .offset(x = x)
                    .width(cell)
                    .fillMaxHeight()
                    .graphicsLayer { scaleX = grow; scaleY = grow; alpha = hlAlpha }
                    .clip(hlShape)
                    .background(scheme.primary.copy(alpha = 0.16f))
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0.20f), 1f to Color.Transparent
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.28f), hlShape)
            )
            Row(Modifier.fillMaxSize()) {
                items.forEachIndexed { index, item ->
                    val selected = index == shown
                    val tint by animateColorAsState(
                        if (selected) scheme.primary else scheme.onSurface.copy(alpha = 0.92f),
                        tween(180), label = "nav-icon"
                    )
                    val lift by animateFloatAsState(if (hovered == index) 1.14f else 1f, spring(0.55f, 500f), label = "nav-lift")
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics(mergeDescendants = true) {
                                role = Role.Tab
                                this.selected = index == selectedIndex
                                onClick { onTabSelected(item.route); true }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = item.label,
                            modifier = Modifier.size(28.dp).graphicsLayer { scaleX = lift; scaleY = lift },
                            tint = tint
                        )
                        Text(
                            item.label,
                            color = tint,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (showSearch) {
            val pressScale by animateFloatAsState(if (searchSelected) 1.04f else 1f, spring(0.6f, 500f), label = "search-s")
            Box(
                Modifier
                    .size(74.dp)
                    .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
                    .liquidGlass(androidx.compose.foundation.shape.CircleShape, if (searchSelected) scheme.primaryContainer else scheme.surfaceContainerHigh, (sweep + 0.5f) % 1f, lens = true)
                    .semantics(mergeDescendants = true) { role = Role.Tab; selected = searchSelected }
                    .clickable {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTabSelected("search")
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (searchSelected) Icons.Filled.Search else Icons.Outlined.Search,
                    "Search",
                    modifier = Modifier.size(30.dp),
                    tint = if (searchSelected) scheme.primary else scheme.onSurface
                )
            }
        }
    }
}

private data class NavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val icon: ImageVector
)
