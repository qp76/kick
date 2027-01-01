package com.kicklite.util

import com.kicklite.BuildConfig

/** Console logging that only runs in debug builds, so release builds stay quiet and fast. */
fun debugLog(message: Any?) {
    if (BuildConfig.DEBUG) println(message)
}
