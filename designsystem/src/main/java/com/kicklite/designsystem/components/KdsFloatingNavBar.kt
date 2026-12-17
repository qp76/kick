@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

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
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kicklite.designsystem.tokens.KdsMotion

/**
 * "Blob dock": a docked bar with rounded top corners. A scalloped blob sits behind the active icon.
 * Press and hold anywhere on the bar and slide: the blob follows your finger, a tooltip with the tab
 * name floats above it, and letting go opens that tab. A plain tap works the same way.
 */
@Composable
fun KdsFloatingNavBar(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val items = remember {
        listOf(
            NavItem("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
            NavItem("search", "Search", Icons.Filled.Search, Icons.Outlined.Search),
            NavItem("following", "Following", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
            NavItem("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }
    val selectedIndex = items.indexOfFirst { it.route == selectedTab }.coerceAtLeast(0)
    val scheme = MaterialTheme.colorScheme
    var hovered by remember { mutableStateOf<Int?>(null) }
    var showTip by remember { mutableStateOf(false) }
    LaunchedEffect(hovered != null) {
        if (hovered != null) { delay(160); showTip = true } else showTip = false
    }
    val blobShape = MaterialShapes.Cookie9Sided.toShape()
    val density = LocalDensity.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        color = scheme.surfaceContainer,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth().height(82.dp).padding(horizontal = 10.dp)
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
            val blob = 50.dp
            val shown = hovered ?: selectedIndex
            val x by animateDpAsState(cell * shown + (cell - blob) / 2, KdsMotion.spatial(), label = "blob-x")
            var turns by remember { mutableIntStateOf(0) }
            LaunchedEffect(shown) { turns++ }
            val rotation by animateFloatAsState(turns * 40f, KdsMotion.spatial(), label = "blob-rot")
            val tipCenter by animateFloatAsState(
                with(density) { (cell * shown + cell / 2 + 10.dp).toPx() },
                spring(dampingRatio = 0.75f, stiffness = 500f), label = "tip-x"
            )

            Box(
                Modifier
                    .offset(x = x, y = 9.dp)
                    .size(blob)
                    .graphicsLayer { rotationZ = rotation }
                    .clip(blobShape)
                    .background(scheme.primary)
            )

            Box(Modifier.fillMaxWidth().fillMaxHeight()) {
                items.forEachIndexed { index, item ->
                    val selected = index == shown
                    val tint by animateColorAsState(
                        if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                        KdsMotion.effects(), label = "nav-icon"
                    )
                    val labelColor by animateColorAsState(
                        if (selected) scheme.primary else scheme.onSurfaceVariant,
                        KdsMotion.effects(), label = "nav-label"
                    )
                    val lift by animateFloatAsState(
                        if (hovered == index) 1.12f else 1f, spring(0.6f, 500f), label = "nav-lift"
                    )
                    Column(
                        Modifier
                            .offset(x = cell * index)
                            .width(cell)
                            .fillMaxHeight()
                            .semantics(mergeDescendants = true) {
                                role = Role.Tab
                                this.selected = index == selectedIndex
                                onClick { onTabSelected(item.route); true }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier.padding(top = 9.dp).size(blob).graphicsLayer { scaleX = lift; scaleY = lift },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.icon,
                                contentDescription = item.label,
                                modifier = Modifier.size(24.dp),
                                tint = tint
                            )
                        }
                        Text(
                            item.label,
                            modifier = Modifier.padding(top = 3.dp),
                            color = labelColor,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }

            val tipIndex = hovered
            if (showTip && tipIndex != null) {
                val gap = with(density) { 14.dp.roundToPx() }
                Popup(
                    popupPositionProvider = object : PopupPositionProvider {
                        override fun calculatePosition(
                            anchorBounds: IntRect, windowSize: IntSize,
                            layoutDirection: LayoutDirection, popupContentSize: IntSize
                        ) = IntOffset(
                            (anchorBounds.left + tipCenter - popupContentSize.width / 2f).toInt()
                                .coerceIn(8, windowSize.width - popupContentSize.width - 8),
                            anchorBounds.top - popupContentSize.height - gap
                        )
                    }
                ) {
                    Surface(shape = RoundedCornerShape(16.dp), color = scheme.inverseSurface, shadowElevation = 6.dp) {
                        Text(
                            items[tipIndex].label,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            color = scheme.inverseOnSurface,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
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
