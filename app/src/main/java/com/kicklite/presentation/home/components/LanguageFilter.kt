@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kicklite.R
import com.kicklite.designsystem.components.KdsPressableSurface

private data class StreamLanguage(
    val code: String?,
    val name: String,
    val flag: String
)

@Composable
fun LanguageFilter(
    selectedLanguage: String?,
    onLanguageSelected: (String?) -> Unit,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val languages = listOf(
        StreamLanguage(null, stringResource(R.string.language_all), "🌍"),
        StreamLanguage("en", "English", "🇺🇸"),
        StreamLanguage("ar", "العربية", "🇩🇿"),
        StreamLanguage("tr", "Türkçe", "🇹🇷"),
        StreamLanguage("fr", "Français", "🇫🇷"),
        StreamLanguage("es", "Español", "🇪🇸"),
        StreamLanguage("de", "Deutsch", "🇩🇪"),
        StreamLanguage("pt", "Português", "🇵🇹"),
        StreamLanguage("it", "Italiano", "🇮🇹"),
        StreamLanguage("ru", "Русский", "🇷🇺"),
        StreamLanguage("uk", "Українська", "🇺🇦"),
        StreamLanguage("pl", "Polski", "🇵🇱"),
        StreamLanguage("nl", "Nederlands", "🇳🇱"),
        StreamLanguage("sv", "Svenska", "🇸🇪"),
        StreamLanguage("ja", "日本語", "🇯🇵"),
        StreamLanguage("ko", "한국어", "🇰🇷"),
        StreamLanguage("zh", "中文", "🇨🇳"),
        StreamLanguage("th", "ไทย", "🇹🇭")
    )
    androidx.compose.foundation.layout.Box(modifier = modifier) {
        KdsPressableSurface(
            onClick = { expanded = true },
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = if (selectedLanguage != null) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh,
            pressedScale = 0.92f
        ) {
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = "Stream language",
                    tint = if (selectedLanguage != null) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(220.dp),
            shape = MaterialTheme.shapes.large
        ) {
            languages.forEach { language ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(language.flag)
                            Text(language.name, style = MaterialTheme.typography.bodyMedium)
                        }
                    },
                    onClick = {
                        expanded = false
                        if (language.code == null) onClearFilter()
                        else onLanguageSelected(language.code)
                    },
                    leadingIcon = if (language.code == selectedLanguage) {
                        { Text("✓", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLargeEmphasized) }
                    } else null
                )
            }
        }
    }
}
