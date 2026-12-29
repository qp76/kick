package com.kicklite.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.kicklite.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val done: Long, val total: Long) : UpdateState
    data class Ready(val info: UpdateInfo, val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

@Singleton
class UpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private val prefs = context.getSharedPreferences("update_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    /** The bottom sheet is shown while this is true. */
    private val _sheetVisible = MutableStateFlow(false)
    val sheetVisible: StateFlow<Boolean> = _sheetVisible.asStateFlow()
    fun setSheetVisible(v: Boolean) { _sheetVisible.value = v }

    private val _notifyEnabled = MutableStateFlow(prefs.getBoolean(KEY_NOTIFY, true))
    val notifyEnabled: StateFlow<Boolean> = _notifyEnabled.asStateFlow()
    fun setNotifyEnabled(v: Boolean) { _notifyEnabled.value = v; prefs.edit().putBoolean(KEY_NOTIFY, v).apply() }

    private val _popupEnabled = MutableStateFlow(prefs.getBoolean(KEY_POPUP, true))
    val popupEnabled: StateFlow<Boolean> = _popupEnabled.asStateFlow()
    fun setPopupEnabled(v: Boolean) { _popupEnabled.value = v; prefs.edit().putBoolean(KEY_POPUP, v).apply() }

    /** [userInitiated] shows the sheet for a found update even when the pop-up is switched off. */
    fun check(userInitiated: Boolean) {
        val current = _state.value
        if (current is UpdateState.Downloading || current is UpdateState.Checking) return
        _state.value = UpdateState.Checking
        scope.launch {
            val info = UpdateChecker.fetchLatest(client)
            _state.value = when {
                info == null -> if (userInitiated) UpdateState.Failed("Couldn't reach the update server.") else UpdateState.Idle
                UpdateChecker.isNewer(info.tag, BuildConfig.VERSION_NAME) -> UpdateState.Available(info)
                else -> UpdateState.UpToDate
            }
            if (_state.value is UpdateState.Available && (userInitiated || _popupEnabled.value)) _sheetVisible.value = true
        }
    }

    fun download() {
        val info = when (val s = _state.value) {
            is UpdateState.Available -> s.info
            is UpdateState.Failed -> (lastInfo ?: return)
            else -> return
        }
        lastInfo = info
        job?.cancel()
        job = scope.launch {
            val dir = File(context.cacheDir, "updates").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
            val file = File(dir, "kick-lite-${info.tag}.apk")
            try {
                _state.value = UpdateState.Downloading(info, 0, info.sizeBytes)
                client.newCall(Request.Builder().url(info.apkUrl).build()).execute().use { resp ->
                    if (!resp.isSuccessful) error("Download failed (${resp.code})")
                    val body = resp.body ?: error("Empty download")
                    val total = body.contentLength().takeIf { it > 0 } ?: info.sizeBytes
                    var done = 0L
                    var lastEmit = 0L
                    body.byteStream().use { input ->
                        file.outputStream().use { output ->
                            val buf = ByteArray(64 * 1024)
                            while (isActive) {
                                val n = input.read(buf)
                                if (n < 0) break
                                output.write(buf, 0, n)
                                done += n
                                if (done - lastEmit > 128 * 1024) {
                                    lastEmit = done
                                    _state.value = UpdateState.Downloading(info, done, total)
                                }
                            }
                        }
                    }
                    if (!isActive) { file.delete(); return@launch }
                }
                _state.value = UpdateState.Ready(info, file)
            } catch (e: Exception) {
                file.delete()
                if (e is kotlinx.coroutines.CancellationException) throw e
                _state.value = UpdateState.Failed(e.message ?: "Download failed.")
            }
        }
    }

    private var lastInfo: UpdateInfo? = null

    fun cancelDownload() {
        job?.cancel()
        _state.value = lastInfo?.let { UpdateState.Available(it) } ?: UpdateState.Idle
    }

    /** Opens the system installer for the downloaded APK (asks for the install permission first if needed). */
    fun install(activityContext: Context) {
        val ready = _state.value as? UpdateState.Ready ?: return
        if (!context.packageManager.canRequestPackageInstalls()) {
            activityContext.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", ready.file)
        activityContext.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    companion object {
        const val KEY_NOTIFY = "notify"
        const val KEY_POPUP = "popup"
        const val KEY_NOTIFIED_TAG = "notified_tag"
    }
}
