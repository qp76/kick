package com.kicklite.data.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kicklite.BuildConfig
import com.kicklite.R
import okhttp3.OkHttpClient

/** Checks for a new release in the background and posts a notification once per version. */
class UpdateWorker(private val ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val prefs = ctx.getSharedPreferences("update_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean(UpdateManager.KEY_NOTIFY, true)) return Result.success()
        val info = UpdateChecker.fetchLatest(OkHttpClient()) ?: return Result.retry()
        if (!UpdateChecker.isNewer(info.tag, BuildConfig.VERSION_NAME)) return Result.success()
        if (prefs.getString(UpdateManager.KEY_NOTIFIED_TAG, null) == info.tag) return Result.success()

        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "App updates", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, com.kicklite.presentation.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Kick Lite update available")
            .setContentText("${info.versionLabel} is ready — tap to update.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(info.notes.take(4).joinToString("\n• ", prefix = "• ")))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(4001, notification) }
        prefs.edit().putString(UpdateManager.KEY_NOTIFIED_TAG, info.tag).apply()
        return Result.success()
    }

    companion object { const val CHANNEL = "app_updates" }
}
