@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kicklite.R
import com.kicklite.data.update.UpdateState

private fun mb(bytes: Long) = "%.1f MB".format(bytes / 1_048_576.0)

/** Bottom sheet that offers, downloads and installs an update without leaving the app. */
@Composable
fun UpdatePrompt(viewModel: UpdateViewModel = hiltViewModel()) {
    val manager = viewModel.manager
    val state by manager.state.collectAsState()
    val visible by manager.sheetVisible.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) { manager.check(userInitiated = false) }
    // Start the installer as soon as the download finishes.
    LaunchedEffect(state) { if (state is UpdateState.Ready && visible) manager.install(context) }

    val info = when (val s = state) {
        is UpdateState.Available -> s.info
        is UpdateState.Downloading -> s.info
        is UpdateState.Ready -> s.info
        else -> null
    }
    if (!visible || (info == null && state !is UpdateState.Failed)) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { if (state !is UpdateState.Downloading) manager.setSheetVisible(false) },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(androidx.compose.ui.graphics.Color(0xFF020802)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(painterResource(R.drawable.kick_splash_logo), null, Modifier.size(44.dp), contentScale = ContentScale.Fit)
                }
                Column {
                    Text(
                        when (state) {
                            is UpdateState.Downloading -> "Downloading update"
                            is UpdateState.Ready -> "Ready to install"
                            is UpdateState.Failed -> "Update failed"
                            else -> "Update available"
                        },
                        style = MaterialTheme.typography.titleLargeEmphasized
                    )
                    Text(
                        buildString {
                            if (info != null) append("Kick Lite ${info.versionLabel}")
                            if (state is UpdateState.Available && info != null && info.sizeBytes > 0) append(" · ${mb(info.sizeBytes)}")
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            (state as? UpdateState.Downloading)?.let { d ->
                val p = if (d.total > 0) (d.done.toFloat() / d.total).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(progress = { p }, Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)))
                Text("${mb(d.done)} of ${mb(d.total)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            (state as? UpdateState.Failed)?.let {
                Text(it.message, color = MaterialTheme.colorScheme.error)
            }
            if (info != null && info.notes.isNotEmpty()) {
                Text("What's new in ${info.versionLabel}", style = MaterialTheme.typography.titleMediumEmphasized)
                Column(
                    Modifier.fillMaxWidth().weightedMax(260).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    info.notes.forEach { line ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(line)
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                when (state) {
                    is UpdateState.Downloading -> TextButton(onClick = { manager.cancelDownload() }) { Text("Cancel") }
                    is UpdateState.Ready -> {
                        TextButton(onClick = { manager.setSheetVisible(false) }) { Text("Later") }
                        Button(onClick = { manager.install(context) }) { Text("Install") }
                    }
                    else -> {
                        TextButton(onClick = { manager.setSheetVisible(false) }) { Text("Later") }
                        Spacer(Modifier.padding(4.dp))
                        Button(onClick = { manager.download() }) { Text(if (state is UpdateState.Failed) "Retry" else "Update") }
                    }
                }
            }
        }
    }
}

private fun Modifier.weightedMax(dp: Int): Modifier = this.then(Modifier.heightIn(max = dp.dp))
