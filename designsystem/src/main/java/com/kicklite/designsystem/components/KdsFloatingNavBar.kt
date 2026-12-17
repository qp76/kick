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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.border
import androidx.compose.animation.core.tween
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

/** Surface colour that turns translucent as glass strength grows (the theme colour is kept). */
@Composable
fun glassColor(base: Color, minAlpha: Float = 0.55f): Color {
    val g = LocalGlassStrength.current
    return base.copy(alpha = 1f - (1f - minAlpha) * g)
}

/**
 * Floating pill navigation, modelled on the Claude app. Icons only. A soft highlight sits behind the
 * active tab. Press and hold anywhere on the pill and slide: the highlight glides with your finger, a
 * bubble with the tab name appears instantly above it, and letting go opens that tab. A plain tap
 * works the same way.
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
    val items = remember(showSearch, showFollowing) {
        listOfNotNull(
            NavItem("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
            NavItem("search", "Search", Icons.Filled.Search, Icons.Outlined.Search).takeIf { showSearch },
            NavItem("following", "Following", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder).takeIf { showFollowing },
            NavItem("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }
    val selectedIndex = items.indexOfFirst { it.route == selectedTab }.coerceAtLeast(0)
    val scheme = MaterialTheme.colorScheme
    var hovered by remember { mutableStateOf<Int?>(null) }
    var lastHovered by remember { mutableStateOf(0) }
    if (hovered != null) lastHovered = hovered!!
    val density = LocalDensity.current
    val pill = RoundedCornerShape(36.dp)

    BoxWithConstraints(modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 6.dp, bottom = 14.dp)) {
        val pillCell = (maxWidth - 16.dp) / items.size
        val tipTarget = with(density) { (8.dp + pillCell * lastHovered + pillCell / 2).toPx() }
        val tipCenter by animateFloatAsState(tipTarget, spring(dampingRatio = 0.8f, stiffness = 700f), label = "tip-x")
        var tipW by remember { mutableStateOf(0) }
        var tipH by remember { mutableStateOf(0) }
        val tipOn by animateFloatAsState(
            if (hovered != null) 1f else 0f, spring(dampingRatio = 0.65f, stiffness = 900f), label = "tip-on"
        )
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(14.dp, pill, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(pill)
                .background(glassColor(scheme.surfaceContainerHigh, 0.6f))
                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.45f), pill)
                .padding(horizontal = 8.dp, vertical = 8.dp)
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
            val x by animateDpAsState(cell * shown, spring(dampingRatio = 0.72f, stiffness = 420f), label = "hl-x")
            val grow by animateFloatAsState(if (hovered != null) 1.08f else 1f, spring(0.6f, 500f), label = "hl-grow")

            Box(
                Modifier
                    .offset(x = x)
                    .width(cell)
                    .fillMaxHeight()
                    .graphicsLayer { scaleX = grow; scaleY = grow }
                    .clip(RoundedCornerShape(26.dp))
                    .background(scheme.primary.copy(alpha = 0.20f))
            )

            Row(Modifier.fillMaxSize()) {
                items.forEachIndexed { index, item ->
                    val selected = index == shown
                    val tint by animateColorAsState(
                        if (selected) scheme.primary else scheme.onSurfaceVariant,
                        tween(180), label = "nav-icon"
                    )
                    val lift by animateFloatAsState(
                        if (hovered == index) 1.18f else 1f, spring(0.55f, 500f), label = "nav-lift"
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics(mergeDescendants = true) {
                                role = Role.Tab
                                this.selected = index == selectedIndex
                                onClick { onTabSelected(item.route); true }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = item.label,
                            modifier = Modifier.size(26.dp).graphicsLayer { scaleX = lift; scaleY = lift },
                            tint = tint
                        )
                    }
                }
            }
        }
        // Tooltip bubble: drawn in the same layout (no popup window), so it appears with the press.
        Text(
            items[lastHovered].label,
            modifier = Modifier
                .onSizeChanged { tipW = it.width; tipH = it.height }
                .offset {
                    val gap = 10.dp.roundToPx()
                    val maxX = (maxWidth.roundToPx() - tipW).coerceAtLeast(0)
                    IntOffset((tipCenter - tipW / 2f).toInt().coerceIn(0, maxX), -tipH - gap)
                }
                .graphicsLayer {
                    alpha = tipOn.coerceIn(0f, 1f)
                    scaleX = 0.7f + 0.3f * tipOn
                    scaleY = 0.7f + 0.3f * tipOn
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                }
                .shadow(8.dp, RoundedCornerShape(18.dp))
                .background(scheme.inverseSurface, RoundedCornerShape(18.dp))
                .padding(horizontal = 20.dp, vertical = 11.dp),
            color = scheme.inverseOnSurface,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

private data class NavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val icon: ImageVector
)
