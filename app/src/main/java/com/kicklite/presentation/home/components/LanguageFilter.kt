package com.kicklite.presentation.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
    val selected = languages.firstOrNull { it.code == selectedLanguage } ?: languages.first()

    androidx.compose.foundation.layout.Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(14.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(selected.flag)
                Text(
                    selected.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(220.dp)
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
                        { Text("✓", color = MaterialTheme.colorScheme.primary) }
                    } else null
                )
            }
        }
    }
}
