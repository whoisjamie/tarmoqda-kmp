package uz.tarmoqda.core.common

import android.util.Log

actual fun platformLog(level: AppLogLevel, tag: String, message: String) {
    when (level) {
        AppLogLevel.DEBUG -> Log.d(tag, message)
        AppLogLevel.INFO -> Log.i(tag, message)
        AppLogLevel.WARN -> Log.w(tag, message)
        AppLogLevel.ERROR -> Log.e(tag, message)
    }
}
