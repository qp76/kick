package com.kicklite.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuite
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/** Material 3 Adaptive navigation: bottom navigation on phones, rail/drawer on wider windows. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun KdsAdaptiveNavigation(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val navigationType = NavigationSuiteScaffoldDefaults.navigationSuiteType(
        currentWindowAdaptiveInfoV2()
    )
    val items = listOf(
        Triple("home", "Home", Icons.Default.Home),
        Triple("search", "Search", Icons.Default.Search),
        Triple("following", "Following", Icons.Default.FavoriteBorder)
    )

    NavigationSuite(
        navigationSuiteType = navigationType,
        modifier = modifier,
        colors = NavigationSuiteDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        items.forEach { (route, label, icon) ->
            NavigationSuiteItem(
                selected = selectedTab == route,
                onClick = {
                    if (hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onTabSelected(route)
                },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) },
                navigationSuiteType = navigationType
            )
        }
    }
}
