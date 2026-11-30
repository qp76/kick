package com.kicklite.designsystem.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kicklite.designsystem.tokens.KdsColor

/**
 * Compact glass navigation. Labels sit below icons at a fixed width so
 * longer destinations never wrap into awkward two-line labels.
 */
@Composable
fun KdsFloatingNavBar(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val items = listOf(
        NavItem("home", "Home", Icons.Default.Home),
        NavItem("search", "Search", Icons.Default.Search),
        NavItem("following", "Following", Icons.Default.Favorite),
        NavItem("settings", "Settings", Icons.Default.Settings)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 9.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.verticalGradient(listOf(Color(0xBFE4E8DD), Color(0x6B79A69A), Color(0xA6111318))))
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.38f), KdsColor.DarkOutline.copy(alpha = 0.20f))),
                RoundedCornerShape(30.dp)
            )
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val selected = selectedTab == item.route
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 68.dp)
                    .animateContentSize(spring(dampingRatio = 0.82f, stiffness = 420f))
                    .clip(RoundedCornerShape(23.dp))
                    .background(
                        if (selected) Brush.linearGradient(
                            listOf(Color(0x8879A69A), Color(0x66193B40))
                        ) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .border(
                        if (selected) 1.dp else 0.dp,
                        if (selected) KdsColor.Brand.copy(alpha = 0.58f) else Color.Transparent,
                        RoundedCornerShape(23.dp)
                    )
                    .clickable {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTabSelected(item.route)
                    }
                    .padding(horizontal = 2.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    modifier = Modifier.size(22.dp),
                    tint = if (selected) KdsColor.DarkText else KdsColor.DarkTextMuted
                )
                Text(
                    text = item.label,
                    modifier = Modifier.padding(top = 4.dp),
                    color = if (selected) KdsColor.DarkText else KdsColor.DarkTextMuted,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

private data class NavItem(val route: String, val label: String, val icon: ImageVector)
