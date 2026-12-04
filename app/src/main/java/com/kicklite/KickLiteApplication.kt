package com.kicklite

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import java.io.File

@HiltAndroidApp
class KickLiteApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                File(filesDir, "last_crash.txt").writeText(
                    "Thread: ${thread.name}\n" + android.util.Log.getStackTraceString(error).take(6000)
                )
            }
            previous?.uncaughtException(thread, error)
        }
    }
}
