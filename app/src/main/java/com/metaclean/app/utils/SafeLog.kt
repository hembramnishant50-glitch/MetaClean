package com.metaclean.app.utils

import android.util.Log
import com.metaclean.app.BuildConfig

/** Never emits sensitive metadata values or GPS coordinates to logcat in release builds. */
object SafeLog {
    private const val TAG = "MetaClean"

    fun d(message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message)
        }
    }

    fun w(message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            Log.w(TAG, message, throwable)
        }
    }

    fun e(message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, message, throwable)
        }
    }
}
