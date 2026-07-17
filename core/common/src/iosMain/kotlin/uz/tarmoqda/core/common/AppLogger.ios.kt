package uz.tarmoqda.core.common

import platform.Foundation.NSLog

actual fun platformLog(level: AppLogLevel, tag: String, message: String) {
    NSLog("[%s] %s: %s", level.name, tag, message)
}
