package com.kicklite.designsystem.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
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
import com.kicklite.designsystem.tokens.KdsColor

@Composable
fun KdsFloatingNavBar(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        NavItem("home", "Home", Icons.Default.Home),
        NavItem("search", "Search", Icons.Default.Search),
        NavItem("following", "Following", Icons.Default.Favorite),
        NavItem("settings", "Settings", Icons.Default.Settings)
    )

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 9.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.verticalGradient(listOf(Color(0xE82A332D), Color(0xF20C100D))))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.045f))), RoundedCornerShape(32.dp))
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val selected = selectedTab == item.route
            Row(
                modifier = Modifier.weight(if (selected) 1.75f else 1f)
                    .heightIn(min = 54.dp)
                    .animateContentSize(spring(dampingRatio = 0.82f, stiffness = 420f))
                    .clip(RoundedCornerShape(27.dp))
                    .background(if (selected) Brush.linearGradient(listOf(KdsColor.Brand.copy(alpha = 0.23f), Color.White.copy(alpha = 0.055f))) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                    .border(if (selected) 1.dp else 0.dp, if (selected) KdsColor.Brand.copy(alpha = 0.42f) else Color.Transparent, RoundedCornerShape(27.dp))
                    .clickable { onTabSelected(item.route) }
                    .padding(horizontal = 9.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(item.icon, contentDescription = item.label, modifier = Modifier.size(21.dp), tint = if (selected) KdsColor.Brand else Color(0xFFA0AAA4))
                if (selected) {
                    Text(
                        item.label,
                        modifier = Modifier.padding(start = 7.dp),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

private data class NavItem(val route: String, val label: String, val icon: ImageVector)
