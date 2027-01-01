@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.settings

import androidx.compose.animation.animateContentSize
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.BlurOff
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import androidx.hilt.navigation.compose.hiltViewModel
import com.kicklite.R
import com.kicklite.designsystem.components.KdsOutlinedButton
import com.kicklite.designsystem.components.KdsPalettePicker
import com.kicklite.designsystem.components.KdsPrimaryButton
import com.kicklite.designsystem.components.KdsPillIconButton
import com.kicklite.designsystem.components.KdsSegmentedControl
import com.kicklite.designsystem.components.KdsSegmentedGroup
import com.kicklite.designsystem.components.KdsSegmentedItem
import com.kicklite.designsystem.components.KdsShapedIconBadge
import com.kicklite.domain.model.ThemePreference

private data class SwitchRow(
    val title: String,
    val description: String,
    val checked: Boolean,
    val onChange: (Boolean) -> Unit,
    val icon: ImageVector,
    val polygon: RoundedPolygon
)

@Composable
fun SettingsScreen(onNavigateBack: () -> Unit, viewModel: ThemeViewModel = hiltViewModel()) {
    val themePreference by viewModel.themePreference.collectAsState()
    val dataSaverVm: DataSaverViewModel = hiltViewModel()
    val dataSaver by dataSaverVm.prefs.enabled.collectAsState()
    val previews by dataSaverVm.prefs.previews.collectAsState()
    val autoHideNavigation by dataSaverVm.prefs.autoHideNavigation.collectAsState()
    val keepScreenOn by dataSaverVm.prefs.keepScreenOn.collectAsState()
    val hapticsEnabled by dataSaverVm.prefs.hapticsEnabled.collectAsState()
    val paletteId by viewModel.paletteId.collectAsState()
    val dynamicColor by viewModel.dynamicColor.collectAsState()
    val amoled by viewModel.amoled.collectAsState()
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val systemDark = isSystemInDarkTheme()
    val previewDark = when (themePreference) {
        ThemePreference.AUTO -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val colorRows = buildList {
        if (dynamicSupported) {
            add(SwitchRow("Material You", "Use your wallpaper colours instead of a preset.", dynamicColor, { viewModel.updateDynamicColor(it) }, Icons.Default.Palette, MaterialShapes.Flower))
        }
        add(SwitchRow("Pure black", "True black surfaces for OLED screens in dark mode.", amoled, { viewModel.updateAmoled(it) }, Icons.Default.DarkMode, MaterialShapes.Cookie9Sided))
    }
    val themeOptions = listOf(
        stringResource(R.string.settings_theme_option_auto_short),
        stringResource(R.string.settings_theme_option_light),
        stringResource(R.string.settings_theme_option_dark)
    )
    val selectedThemeIndex = when (themePreference) {
        ThemePreference.AUTO -> 0
        ThemePreference.LIGHT -> 1
        ThemePreference.DARK -> 2
    }

    val swipeGestures by dataSaverVm.prefs.swipeGestures.collectAsState()
    val pipEnabled by dataSaverVm.prefs.pipEnabled.collectAsState()
    val backgroundPlay by dataSaverVm.prefs.backgroundPlay.collectAsState()
    val launchAnimation by dataSaverVm.prefs.launchAnimation.collectAsState()
    val backgroundEffect by dataSaverVm.prefs.backgroundEffect.collectAsState()
    val playerRows = listOf(
        SwitchRow("Swipe for brightness & volume", "In fullscreen, swipe the left side for brightness and the right side for volume.", swipeGestures, { dataSaverVm.prefs.setSwipeGestures(it) }, Icons.Default.TouchApp, MaterialShapes.Cookie9Sided),
        SwitchRow("Picture-in-picture", "Keep the stream in a small window when you leave the app.", pipEnabled, { dataSaverVm.prefs.setPipEnabled(it) }, Icons.Default.PictureInPictureAlt, MaterialShapes.Clover4Leaf),
        SwitchRow("Background play", "Keep audio going when the screen is off or the app is closed.", backgroundPlay, { dataSaverVm.prefs.setBackgroundPlay(it) }, Icons.Default.Headphones, MaterialShapes.Cookie7Sided)
    )
    val uiScale by dataSaverVm.prefs.uiScale.collectAsState()
    val glass by dataSaverVm.prefs.glass.collectAsState()
    val liquidGlass by dataSaverVm.prefs.liquidGlass.collectAsState()
    val glassStrength by dataSaverVm.prefs.glassStrength.collectAsState()
    val navSearch by dataSaverVm.prefs.navSearch.collectAsState()
    val navFollowing by dataSaverVm.prefs.navFollowing.collectAsState()
    val topRefresh by dataSaverVm.prefs.topRefresh.collectAsState()
    val topLanguage by dataSaverVm.prefs.topLanguage.collectAsState()
    val reduceTransparency by dataSaverVm.prefs.reduceTransparency.collectAsState()
    val batteryFallback by dataSaverVm.prefs.batterySaverFallback.collectAsState()
    val cardCorners by dataSaverVm.prefs.cardCorners.collectAsState()
    val customizeRows = listOf(
        SwitchRow("Glass blur", "Frosted, see-through menus and navigation bar, and the page blurs behind the account menu.", glass, { dataSaverVm.prefs.setGlass(it) }, Icons.Default.BlurOn, MaterialShapes.Flower),
        SwitchRow("Liquid glass", "iOS 26 style: buttons, cards and lists turn into shiny translucent glass with light reflections.", liquidGlass, { dataSaverVm.prefs.setLiquidGlass(it) }, Icons.Default.AutoAwesome, MaterialShapes.Flower),
        SwitchRow("Reduce transparency", "Solid surfaces instead of glass, with no lens effect. Easier to read and lighter on slow phones.", reduceTransparency, { dataSaverVm.prefs.setReduceTransparency(it) }, Icons.Default.BlurOff, MaterialShapes.Clover4Leaf),
        SwitchRow("Battery Saver effects", "When Android Battery Saver is on, pause glass effects and falling particles.", batteryFallback, { dataSaverVm.prefs.setBatterySaverFallback(it) }, Icons.Default.BatterySaver, MaterialShapes.Cookie9Sided),
        SwitchRow("Search tab", "Show Search in the navigation bar.", navSearch, { dataSaverVm.prefs.setNavSearch(it) }, Icons.Default.Search, MaterialShapes.Clover4Leaf),
        SwitchRow("Following tab", "Show Following in the navigation bar.", navFollowing, { dataSaverVm.prefs.setNavFollowing(it) }, Icons.Default.Favorite, MaterialShapes.Cookie9Sided),
        SwitchRow("Refresh button", "Show the refresh button at the top of Home.", topRefresh, { dataSaverVm.prefs.setTopRefresh(it) }, Icons.Default.Refresh, MaterialShapes.Cookie7Sided),
        SwitchRow("Language filter", "Show the language filter at the top of Home.", topLanguage, { dataSaverVm.prefs.setTopLanguage(it) }, Icons.Default.Language, MaterialShapes.Cookie6Sided)
    )
    val effectRows = listOf(
        SwitchRow("Launch animation", "Play the particle logo animation when the app opens.", launchAnimation, { dataSaverVm.prefs.setLaunchAnimation(it) }, Icons.Default.PlayCircle, MaterialShapes.Flower)
    )
    val playbackRows = listOf(
        SwitchRow("Data saver", "Use less mobile data while watching streams.", dataSaver, { dataSaverVm.prefs.setEnabled(it) }, Icons.Default.DataSaverOn, MaterialShapes.Cookie9Sided),
        SwitchRow("Live previews", "Show muted previews while exploring channels.", previews, { dataSaverVm.prefs.setPreviews(it) }, Icons.Default.Videocam, MaterialShapes.Clover4Leaf)
    )
    val interfaceRows = listOf(
        SwitchRow("Auto-hide navigation", "Keep the feed clear while scrolling down.", autoHideNavigation, { dataSaverVm.prefs.setAutoHideNavigation(it) }, Icons.Default.VisibilityOff, MaterialShapes.Cookie12Sided),
        SwitchRow("Keep screen awake", "Prevent sleep while a stream or video is open.", keepScreenOn, { dataSaverVm.prefs.setKeepScreenOn(it) }, Icons.Default.LightMode, MaterialShapes.Cookie7Sided),
        SwitchRow("Navigation haptics", "Use subtle feedback when changing tabs.", hapticsEnabled, { dataSaverVm.prefs.setHapticsEnabled(it) }, Icons.Default.Vibration, MaterialShapes.Cookie6Sided)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "PREFERENCES",
                        style = MaterialTheme.typography.labelLargeEmphasized.copy(letterSpacing = 1.6.sp)
                    )
                },
                navigationIcon = {
                    KdsPillIconButton(
                        icon = Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        onClick = onNavigateBack,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Make Kick yours",
                        style = MaterialTheme.typography.headlineLargeEmphasized,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "A few thoughtful controls to shape how you watch.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                SettingsSectionHeader("APPEARANCE")
                // One segment, so it gets the full 24dp outer corners.
                KdsSegmentedItem(index = 0, count = 1) {
                    Column(
                        Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KdsShapedIconBadge(Icons.Default.Palette, polygon = MaterialShapes.Cookie12Sided)
                            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                Text(
                                    stringResource(R.string.settings_theme_section_title),
                                    style = MaterialTheme.typography.titleMediumEmphasized
                                )
                                Text(
                                    stringResource(R.string.settings_theme_section_description),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        // Connected button group: each option morphs between a 12dp squircle and a pill.
                        KdsSegmentedControl(
                            options = themeOptions,
                            selectedIndex = selectedThemeIndex,
                            onSelectionChanged = { index ->
                                viewModel.updateThemePreference(
                                    when (index) {
                                        1 -> ThemePreference.LIGHT
                                        2 -> ThemePreference.DARK
                                        else -> ThemePreference.AUTO
                                    }
                                )
                            }
                        )
                    }
                }
            }
            item {
                SettingsSectionHeader("COLORS")
                KdsSegmentedGroup {
                    KdsSegmentedItem(index = 0, count = colorRows.size + 1) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            KdsPalettePicker(
                                selectedId = paletteId,
                                darkTheme = previewDark,
                                amoled = amoled,
                                enabled = !dynamicColor,
                                onSelect = { viewModel.updatePalette(it.id) }
                            )
                        }
                    }
                    colorRows.forEachIndexed { i, row ->
                        KdsSegmentedItem(
                            index = i + 1,
                            count = colorRows.size + 1,
                            onClick = { row.onChange(!row.checked) }
                        ) { PreferenceSwitchRow(row) }
                    }
                }
            }
            item {
                SettingsSectionHeader("PLAYBACK & DATA")
                SwitchGroup(playbackRows)
            }
            item {
                SettingsSectionHeader("PLAYER")
                SwitchGroup(playerRows)
            }
            item {
                SettingsSectionHeader("EFFECTS")
                KdsSegmentedGroup {
                    KdsSegmentedItem(index = 0, count = 2, onClick = { dataSaverVm.prefs.setLaunchAnimation(!launchAnimation) }) {
                        PreferenceSwitchRow(effectRows[0])
                    }
                    KdsSegmentedItem(index = 1, count = 2) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Background effect", style = MaterialTheme.typography.titleMediumEmphasized)
                            Text(
                                "Soft falling snow, sakura petals or twinkling stars above the app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            KdsSegmentedControl(
                                options = listOf("Off", "Snow", "Sakura", "Stars"),
                                selectedIndex = backgroundEffect,
                                onSelectionChanged = { dataSaverVm.prefs.setBackgroundEffect(it) }
                            )
                        }
                    }
                }
            }
            item {
                SettingsSectionHeader("CUSTOMIZE")
                SwitchGroup(customizeRows)
                Spacer(Modifier.height(10.dp))
                KdsSegmentedItem(index = 0, count = 1) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Card corners", style = MaterialTheme.typography.titleMediumEmphasized)
                        Text(
                            "How round cards, menus and sheets are.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        KdsSegmentedControl(
                            options = listOf("Sharper", "Default", "Rounder"),
                            selectedIndex = cardCorners,
                            onSelectionChanged = { dataSaverVm.prefs.setCardCorners(it) }
                        )
                    }
                }
                if (glass) {
                    Spacer(Modifier.height(10.dp))
                    KdsSegmentedItem(index = 0, count = 1) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Glass strength · $glassStrength%", style = MaterialTheme.typography.titleMediumEmphasized)
                            androidx.compose.material3.Slider(
                                value = glassStrength.toFloat(),
                                onValueChange = { dataSaverVm.prefs.setGlassStrength((it / 5f).roundToInt() * 5) },
                                valueRange = 0f..100f
                            )
                        }
                    }
                }
                if (liquidGlass) {
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassOptions(dataSaverVm.prefs)
                }
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.TextButton(onClick = { dataSaverVm.prefs.resetCustomization() }) {
                    Text("Reset customization")
                }
            }
            item {
                SettingsSectionHeader("INTERFACE SIZE")
                KdsSegmentedItem(index = 0, count = 1) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Interface size · $uiScale%", style = MaterialTheme.typography.titleMediumEmphasized)
                        Text(
                            "Make everything a little smaller or larger.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        androidx.compose.material3.Slider(
                            value = uiScale.toFloat(),
                            onValueChange = { dataSaverVm.prefs.setUiScale((it / 5f).roundToInt() * 5) },
                            valueRange = 85f..115f,
                            steps = 5
                        )
                    }
                }
            }
            item {
                SettingsSectionHeader("INTERFACE")
                SwitchGroup(interfaceRows)
            }
            item {
                Text(
                    "Kick Lite · Preferences",
                    Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 14.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        title,
        Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 10.dp),
        style = MaterialTheme.typography.labelLargeEmphasized.copy(letterSpacing = 1.5.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Segmented settings card: rows are separate segments (24dp outer / 4dp inner corners, 2dp gaps). */
@Composable
private fun SwitchGroup(rows: List<SwitchRow>) {
    KdsSegmentedGroup {
        rows.forEachIndexed { index, row ->
            KdsSegmentedItem(
                index = index,
                count = rows.size,
                onClick = { row.onChange(!row.checked) }
            ) {
                PreferenceSwitchRow(row)
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(row: SwitchRow) {
    Row(
        Modifier.fillMaxWidth().animateContentSize().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KdsShapedIconBadge(row.icon, polygon = row.polygon)
        Column(
            Modifier.weight(1f).padding(start = 14.dp, end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(row.title, style = MaterialTheme.typography.titleMediumEmphasized)
            Text(
                row.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Expressive switch: thumb grows on press and carries a check / close glyph.
        Switch(
            checked = row.checked,
            onCheckedChange = row.onChange,
            thumbContent = {
                Icon(
                    imageVector = if (row.checked) Icons.Filled.Check else Icons.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedIconColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                uncheckedIconColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        )
    }
}


@Composable
private fun LiquidGlassOptions(prefs: com.kicklite.data.local.DataSaverPreferences) {
    val lens by prefs.glassLens.collectAsState()
    val tilt by prefs.glassTilt.collectAsState()
    val refraction by prefs.glassRefraction.collectAsState()
    val thickness by prefs.glassThickness.collectAsState()
    val blur by prefs.glassBlur.collectAsState()
    val dispersion by prefs.glassDispersion.collectAsState()
    val highlight by prefs.glassHighlight.collectAsState()
    val tint by prefs.glassTint.collectAsState()
    @Composable
    fun Opt(title: String, value: Int, onChange: (Int) -> Unit) {
        Column {
            Text("$title \u00B7 $value%", style = MaterialTheme.typography.titleSmall)
            androidx.compose.material3.Slider(
                value = value.toFloat(),
                onValueChange = { onChange((it / 5f).roundToInt() * 5) },
                valueRange = 0f..100f
            )
        }
    }
    KdsSegmentedItem(index = 0, count = 1) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Liquid glass options", style = MaterialTheme.typography.titleMediumEmphasized)
            Text(
                "Real glass lens (Android 13+) bends and blurs what is behind the navigation bar. Older phones use the classic shiny look.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Real glass lens", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Switch(checked = lens, onCheckedChange = { prefs.setGlassLens(it) })
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Light follows tilt", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Switch(checked = tilt, onCheckedChange = { prefs.setGlassTilt(it) })
            }
            Opt("Refraction", refraction) { prefs.setGlassRefraction(it) }
            Opt("Edge thickness", thickness) { prefs.setGlassThickness(it) }
            Opt("Blur", blur) { prefs.setGlassBlur(it) }
            Opt("Rainbow edge", dispersion) { prefs.setGlassDispersion(it) }
            Opt("Highlight", highlight) { prefs.setGlassHighlight(it) }
            Opt("Tint", tint) { prefs.setGlassTint(it) }
            androidx.compose.material3.TextButton(onClick = { prefs.resetLiquidGlass() }) { Text("Reset glass options") }
        }
    }
}
