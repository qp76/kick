@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.kicklite.presentation.about

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.kicklite.BuildConfig
import com.kicklite.data.update.UpdateState
import com.kicklite.designsystem.components.KdsPillIconButton
import com.kicklite.designsystem.components.KdsSegmentedGroup
import com.kicklite.designsystem.components.KdsSegmentedItem
import java.io.File

private const val REPO_URL = "https://github.com/qp76/kick"
private const val OWNER = "qp76"

@Composable
fun AboutScreen(onBack: () -> Unit, viewModel: UpdateViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val manager = viewModel.manager
    val state by manager.state.collectAsState()
    val notify by manager.notifyEnabled.collectAsState()
    val popup by manager.popupEnabled.collectAsState()

    fun open(url: String) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
    fun share(text: String) {
        runCatching {
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
        }
    }
    fun sendLog() {
        val crash = runCatching { File(context.filesDir, "last_crash.txt").takeIf { it.exists() }?.readText() }.getOrNull()
        share(
            "Kick Lite ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
                "Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}\n\n" +
                (crash ?: "No crash recorded.")
        )
    }

    val statusText = when (val s = state) {
        UpdateState.Checking -> "Checking…"
        UpdateState.UpToDate -> "You're on the latest version (${BuildConfig.VERSION_NAME})"
        is UpdateState.Available -> "${s.info.versionLabel} is available"
        is UpdateState.Downloading -> "Downloading…"
        is UpdateState.Ready -> "Ready to install"
        is UpdateState.Failed -> s.message
        else -> "Version ${BuildConfig.VERSION_NAME}"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("About Kick Lite", style = MaterialTheme.typography.titleLargeEmphasized) },
                navigationIcon = {
                    KdsPillIconButton(
                        icon = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text("Creator", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 6.dp))
            }
            item {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AsyncImage(
                        model = "https://github.com/$OWNER.png",
                        contentDescription = null,
                        modifier = Modifier.size(112.dp).clip(CircleShape).border(3.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Text(OWNER, style = MaterialTheme.typography.headlineSmallEmphasized)
                    Surface(
                        onClick = { open("https://github.com/$OWNER") },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text("github.com/$OWNER", Modifier.padding(horizontal = 18.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    // Little terminal card.
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                            listOf(Color(0xFFFF5F56), Color(0xFFFFBD2E), Color(0xFF27C93F)).forEach {
                                Box(Modifier.size(8.dp).background(it, CircleShape))
                            }
                        }
                        val mono = FontFamily.Monospace
                        Row { Text("$ ", color = Color(0xFF53FC18), fontFamily = mono); Text("kicklite --version", fontFamily = mono) }
                        Text("  ${BuildConfig.VERSION_NAME}", fontFamily = mono)
                        Text("// made for Kick streams", fontFamily = mono, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("// thanks for being here :)", fontFamily = mono, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$", fontFamily = mono, color = Color(0xFF53FC18))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ActionCircle(Icons.Default.StarBorder, "Star") { open(REPO_URL) }
                        ActionCircle(Icons.Default.Share, "Share") { share("Kick Lite — a lightweight Kick client: $REPO_URL") }
                        ActionCircle(Icons.Default.BugReport, "Send log") { sendLog() }
                    }
                }
            }
            item {
                KdsSegmentedGroup {
                    KdsSegmentedItem(0, 3, onClick = {
                        if (state is UpdateState.Available || state is UpdateState.Ready || state is UpdateState.Downloading) manager.setSheetVisible(true)
                        else manager.check(userInitiated = true)
                    }) {
                        AboutRow(Icons.Default.SystemUpdate, "Check for updates", statusText)
                    }
                    KdsSegmentedItem(1, 3, onClick = { manager.setNotifyEnabled(!notify) }) {
                        AboutRow(Icons.Default.Notifications, "Notify about updates", "Get a notification when a new version is out") {
                            Switch(checked = notify, onCheckedChange = { manager.setNotifyEnabled(it) })
                        }
                    }
                    KdsSegmentedItem(2, 3, onClick = { manager.setPopupEnabled(!popup) }) {
                        AboutRow(Icons.Default.Campaign, "Update pop-up", "Show the update sheet when the app opens") {
                            Switch(checked = popup, onCheckedChange = { manager.setPopupEnabled(it) })
                        }
                    }
                }
            }
            item {
                KdsSegmentedGroup {
                    KdsSegmentedItem(0, 3, onClick = { open("$REPO_URL/issues") }) { AboutRow(Icons.Default.Groups, "Issue reporters", null, chevron = true) }
                    KdsSegmentedItem(1, 3, onClick = { open("$REPO_URL/graphs/contributors") }) { AboutRow(Icons.Default.Groups, "Contributors", null, chevron = true) }
                    KdsSegmentedItem(2, 3, onClick = { open(REPO_URL) }) { AboutRow(Icons.Default.Code, "Source code", null, chevron = true) }
                }
            }
        }
    }
}

@Composable
private fun ActionCircle(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(icon, label, Modifier.size(26.dp)) }
        }
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    chevron: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(26.dp))
        Column(Modifier.weight(1f).padding(start = 18.dp, end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) trailing()
        if (chevron) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
