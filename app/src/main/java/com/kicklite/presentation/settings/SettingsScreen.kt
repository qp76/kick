package com.kicklite.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import com.kicklite.R
import com.kicklite.designsystem.components.KdsSegmentedControl
import com.kicklite.designsystem.components.KdsSurfaceCard
import com.kicklite.domain.model.ThemePreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: ThemeViewModel = hiltViewModel()
) {
    val themePreference by viewModel.themePreference.collectAsState()
    val dataSaverVm: DataSaverViewModel = hiltViewModel()
    val dataSaver by dataSaverVm.prefs.enabled.collectAsState()
    val previews by dataSaverVm.prefs.previews.collectAsState()
    val autoHideNavigation by dataSaverVm.prefs.autoHideNavigation.collectAsState()
    val keepScreenOn by dataSaverVm.prefs.keepScreenOn.collectAsState()
    val hapticsEnabled by dataSaverVm.prefs.hapticsEnabled.collectAsState()
    val themeOptions = listOf(
        stringResource(R.string.settings_theme_option_auto),
        stringResource(R.string.settings_theme_option_light),
        stringResource(R.string.settings_theme_option_dark)
    )
    val selectedThemeIndex = when (themePreference) {
        ThemePreference.AUTO -> 0
        ThemePreference.LIGHT -> 1
        ThemePreference.DARK -> 2
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.settings_title), fontWeight = FontWeight.SemiBold) },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "Shape your viewing experience",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                SettingsSectionHeader(title = stringResource(R.string.settings_theme_section_title))
                KdsSurfaceCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            stringResource(R.string.settings_theme_section_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Start
                        )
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
                SettingsSectionHeader(title = stringResource(R.string.settings_playback_data_section_title))
                KdsSurfaceCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                        PreferenceSwitchRow(
                            title = "Data saver",
                            description = "Uses a lower stream quality when available to reduce mobile data.",
                            checked = dataSaver,
                            onCheckedChange = { dataSaverVm.prefs.setEnabled(it) },
                            icon = Icons.Default.PlayArrow
                        )
                        PreferenceSwitchRow(
                            title = "Live previews",
                            description = "Allow muted live previews in native discovery screens.",
                            checked = previews,
                            onCheckedChange = { dataSaverVm.prefs.setPreviews(it) },
                            icon = Icons.Default.Palette
                        )
                    }
                }
            }
            item {
                SettingsSectionHeader(title = "Interface & experience")
                KdsSurfaceCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                        PreferenceSwitchRow(
                            title = "Auto-hide navigation",
                            description = "Hide the floating navigation while scrolling down on Home; reveal it when scrolling up.",
                            checked = autoHideNavigation,
                            onCheckedChange = { dataSaverVm.prefs.setAutoHideNavigation(it) },
                            icon = Icons.Default.Settings
                        )
                        PreferenceSwitchRow(
                            title = "Keep screen awake",
                            description = "Prevent the display from sleeping while a stream or video is open.",
                            checked = keepScreenOn,
                            onCheckedChange = { dataSaverVm.prefs.setKeepScreenOn(it) },
                            icon = Icons.Default.PlayArrow
                        )
                        PreferenceSwitchRow(
                            title = "Navigation haptics",
                            description = "Use a subtle vibration when switching app tabs.",
                            checked = hapticsEnabled,
                            onCheckedChange = { dataSaverVm.prefs.setHapticsEnabled(it) },
                            icon = Icons.Default.Settings
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Start
    )
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector = Icons.Default.Settings
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(42.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f).padding(start = 14.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Start
            )
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
