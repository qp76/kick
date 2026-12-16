@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.profile

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.graphics.shapes.RoundedPolygon
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.kicklite.designsystem.components.KdsOutlinedButton
import com.kicklite.designsystem.components.KdsPillIconButton
import com.kicklite.designsystem.components.KdsSegmentedGroup
import com.kicklite.designsystem.components.KdsSegmentedItem
import com.kicklite.designsystem.components.KdsShapedAvatar
import com.kicklite.designsystem.components.KdsShapedIconBadge
import com.kicklite.presentation.settings.KickAuthViewModel

private data class ProfileLink(
    val title: String,
    val icon: ImageVector,
    val polygon: RoundedPolygon,
    val onClick: () -> Unit
)

/** Account page in the style of the official app: profile card, grouped links, log out. */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenFollowing: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit = {},
    viewModel: KickAuthViewModel = hiltViewModel()
) {
    val signedIn by viewModel.signedIn.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val context = LocalContext.current

    // After logging out there is nothing to show here.
    LaunchedEffect(signedIn) { if (!signedIn) onBack() }
    LaunchedEffect(Unit) { viewModel.refreshProfile() }

    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    val slug = profile?.slug
    val accountLinks = buildList {
        if (!slug.isNullOrBlank()) {
            add(ProfileLink("My channel", Icons.Default.PlayArrow, MaterialShapes.Cookie9Sided) { onOpenChannel(slug) })
        }
        add(ProfileLink("Following", Icons.Default.Favorite, MaterialShapes.Clover4Leaf) { onOpenFollowing() })
    }
    val preferenceLinks = listOf(
        ProfileLink("Appearance & colors", Icons.Default.Palette, MaterialShapes.Flower) { onOpenSettings() }
    )
    val supportLinks = listOf(
        ProfileLink("Send feedback", Icons.Default.Email, MaterialShapes.Cookie7Sided) {
            openUrl("https://github.com/qp76/kick/issues")
        },
        ProfileLink("About & updates", Icons.Default.Info, MaterialShapes.Flower) { onOpenAbout() },
        ProfileLink("Legal policies", Icons.Default.Info, MaterialShapes.Cookie6Sided) {
            openUrl("https://kick.com/terms-of-service")
        }
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Account",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleLargeEmphasized
                    )
                },
                navigationIcon = {
                    KdsPillIconButton(
                        icon = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                },
                actions = { Box(Modifier.size(56.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item {
                // Profile card: blurred banner behind the round avatar, name with global badges beside it.
                val badges by androidx.compose.runtime.produceState(emptyList<com.kicklite.data.remote.UserBadge>(), profile?.name) {
                    value = profile?.name?.let { runCatching { viewModel.badges(it) }.getOrDefault(emptyList()) }.orEmpty()
                }
                val fetchedBanner by androidx.compose.runtime.produceState<String?>(null, profile?.slug, profile?.name) {
                    if (profile?.bannerUrl.isNullOrBlank()) {
                        val s = profile?.slug ?: profile?.name?.lowercase()?.replace('_', '-')
                        value = s?.let { viewModel.bannerFor(it) }
                    }
                }
                val backdrop = profile?.bannerUrl?.takeIf { it.isNotBlank() } ?: fetchedBanner ?: profile?.avatarUrl
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(32.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Box(Modifier.matchParentSize()) {
                        if (!backdrop.isNullOrBlank()) {
                            AsyncImage(
                                model = backdrop,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize().blur(6.dp),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                Modifier.fillMaxSize().background(
                                    Brush.linearGradient(
                                        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer)
                                    )
                                )
                            )
                        }
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.10f),
                                    1f to MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f)
                                )
                            )
                        )
                    }
                    Column(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 34.dp, bottom = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            Modifier
                                .size(112.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(4.dp)
                                .clip(CircleShape)
                        ) {
                            if (!profile?.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = profile?.avatarUrl,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.align(Alignment.Center).size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                profile?.name ?: "Kick account",
                                style = MaterialTheme.typography.headlineSmallEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            badges.take(6).forEach { badge ->
                                AsyncImage(
                                    model = badge.imageUrl,
                                    contentDescription = badge.name,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Text(
                            if (!slug.isNullOrBlank()) "kick.com/$slug" else "Signed in with Kick",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val levelVm: LevelViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                        val level by levelVm.levels.info.collectAsState()
                        androidx.compose.runtime.LaunchedEffect(profile?.name) { levelVm.levels.setAccount(profile?.name) }
                        Column(
                            Modifier.fillMaxWidth().padding(top = 14.dp, start = 8.dp, end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                androidx.compose.material3.Surface(
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    color = Color(0xFF53FC18)
                                ) {
                                    Text(
                                        "LVL ${level.level}",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        color = Color.Black,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Text(
                                    "${level.xpInLevel} / ${level.xpForNext} XP",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { level.progress },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(androidx.compose.foundation.shape.CircleShape),
                                color = Color(0xFF53FC18),
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            Text(
                                "Kick Lite level · earn XP by watching and chatting",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item { LinkSection("ACCOUNT", accountLinks) }
            item { LinkSection("PREFERENCES", preferenceLinks) }
            item { LinkSection("SUPPORT & LEGAL", supportLinks) }
            item {
                Column(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        "KICK",
                        color = MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.headlineMediumEmphasized.copy(letterSpacing = 2.sp)
                    )
                    KdsOutlinedButton(
                        text = "Log out",
                        onClick = { viewModel.signOut() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun LinkSection(title: String, links: List<ProfileLink>) {
    Column {
        Text(
            title,
            Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 10.dp),
            style = MaterialTheme.typography.labelLargeEmphasized.copy(letterSpacing = 1.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        KdsSegmentedGroup {
            links.forEachIndexed { index, link ->
                KdsSegmentedItem(index = index, count = links.size, onClick = link.onClick) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KdsShapedIconBadge(link.icon, polygon = link.polygon)
                        Text(
                            link.title,
                            modifier = Modifier.weight(1f).padding(start = 14.dp),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            Icons.Default.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
