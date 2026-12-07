@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.selection.selectable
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
 * "Blob dock": a docked bar with rounded top corners. A single scalloped blob slides between tabs on
 * a bouncy spring and turns a notch every time it lands, carrying the active icon. Labels sit under
 * every icon; only the active one lights up.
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
    val blobShape = remember { MaterialShapes.Cookie9Sided.toShape() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        color = scheme.surfaceContainer,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(82.dp).padding(horizontal = 10.dp)
        ) {
            val cell = maxWidth / items.size
            val blob = 50.dp
            val x by animateDpAsState(cell * selectedIndex + (cell - blob) / 2, KdsMotion.spatial(), label = "blob-x")
            var turns by remember { mutableIntStateOf(0) }
            LaunchedEffect(selectedIndex) { turns++ }
            val rotation by animateFloatAsState(turns * 40f, KdsMotion.spatial(), label = "blob-rot")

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
                    val selected = index == selectedIndex
                    val interaction = remember { MutableInteractionSource() }
                    val tint by animateColorAsState(
                        if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                        KdsMotion.effects(), label = "nav-icon"
                    )
                    val labelColor by animateColorAsState(
                        if (selected) scheme.primary else scheme.onSurfaceVariant,
                        KdsMotion.effects(), label = "nav-label"
                    )
                    Column(
                        Modifier
                            .offset(x = cell * index)
                            .width(cell)
                            .fillMaxHeight()
                            .kdsPressScale(interaction, 0.92f)
                            .selectable(
                                selected = selected,
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTabSelected(item.route)
                                }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.padding(top = 9.dp).size(blob), contentAlignment = Alignment.Center) {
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
        }
    }
}

private data class NavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val icon: ImageVector
)
