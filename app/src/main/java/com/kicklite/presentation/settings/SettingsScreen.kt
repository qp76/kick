package com.kicklite.presentation.settings

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kicklite.R
import com.kicklite.designsystem.components.KdsSegmentedControl
import com.kicklite.domain.model.ThemePreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onNavigateBack: () -> Unit, viewModel: ThemeViewModel = hiltViewModel()) {
    val themePreference by viewModel.themePreference.collectAsState()
    val dataSaverVm: DataSaverViewModel = hiltViewModel()
    val dataSaver by dataSaverVm.prefs.enabled.collectAsState()
    val previews by dataSaverVm.prefs.previews.collectAsState()
    val autoHideNavigation by dataSaverVm.prefs.autoHideNavigation.collectAsState()
    val keepScreenOn by dataSaverVm.prefs.keepScreenOn.collectAsState()
    val hapticsEnabled by dataSaverVm.prefs.hapticsEnabled.collectAsState()
    val themeOptions = listOf(stringResource(R.string.settings_theme_option_auto), stringResource(R.string.settings_theme_option_light), stringResource(R.string.settings_theme_option_dark))
    val selectedThemeIndex = when (themePreference) { ThemePreference.AUTO -> 0; ThemePreference.LIGHT -> 1; ThemePreference.DARK -> 2 }

    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = {
        TopAppBar(
            title = { Text("PREFERENCES", style = MaterialTheme.typography.labelLarge, letterSpacing = 1.6.sp, fontWeight = FontWeight.ExtraBold) },
            navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back)) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Make Kick yours", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                    Text("A few thoughtful controls to shape how you watch.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                SettingsSectionHeader("APPEARANCE")
                SettingsGroup {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingsIcon(Icons.Default.Palette)
                            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                                Text(stringResource(R.string.settings_theme_section_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.settings_theme_section_description), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        KdsSegmentedControl(
                            options = themeOptions,
                            selectedIndex = selectedThemeIndex,
                            onSelectionChanged = { index ->
                                viewModel.updateThemePreference(when (index) { 1 -> ThemePreference.LIGHT; 2 -> ThemePreference.DARK; else -> ThemePreference.AUTO })
                            }
                        )
                    }
                }
            }
            item {
                SettingsSectionHeader("PLAYBACK & DATA")
                SettingsGroup {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        PreferenceSwitchRow("Data saver", "Use less mobile data while watching streams.", dataSaver, { dataSaverVm.prefs.setEnabled(it) }, Icons.Default.PlayArrow)
                        SettingsDivider()
                        PreferenceSwitchRow("Live previews", "Show muted previews while exploring channels.", previews, { dataSaverVm.prefs.setPreviews(it) }, Icons.Default.Palette)
                    }
                }
            }
            item {
                SettingsSectionHeader("INTERFACE")
                SettingsGroup {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        PreferenceSwitchRow("Auto-hide navigation", "Keep the feed clear while scrolling down.", autoHideNavigation, { dataSaverVm.prefs.setAutoHideNavigation(it) }, Icons.Default.Settings)
                        SettingsDivider()
                        PreferenceSwitchRow("Keep screen awake", "Prevent sleep while a stream or video is open.", keepScreenOn, { dataSaverVm.prefs.setKeepScreenOn(it) }, Icons.Default.PlayArrow)
                        SettingsDivider()
                        PreferenceSwitchRow("Navigation haptics", "Use subtle feedback when changing tabs.", hapticsEnabled, { dataSaverVm.prefs.setHapticsEnabled(it) }, Icons.Default.Settings)
                    }
                }
            }
            item { Text("Kick Lite · Preferences", Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 14.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(title, Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 9.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.5.sp)
}
@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Card(modifier = Modifier.animateContentSize(), shape = RoundedCornerShape(30.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))) { content() }
}
@Composable
private fun SettingsIcon(icon: ImageVector) {
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
    }
}
@Composable
private fun SettingsDivider() { androidx.compose.material3.Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) }
@Composable
private fun PreferenceSwitchRow(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, icon: ImageVector = Icons.Default.Settings) {
    Row(Modifier.fillMaxWidth().animateContentSize().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        SettingsIcon(icon)
        Column(Modifier.weight(1f).padding(start = 13.dp, end = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onCheckedChange, colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = MaterialTheme.colorScheme.primary, uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant))
    }
}
