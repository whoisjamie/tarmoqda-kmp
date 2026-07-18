package uz.tarmoqda.core.platform

import android.content.Context

private var applicationContext: Context? = null

/**
 * Must be called once from the composition root (`Activity.onCreate`) before any other Android
 * function in this module that needs a [Context] (e.g. [applyLanguageOverride], [observeConnectivity]).
 */
fun initPlatformContext(context: Context) {
    applicationContext = context.applicationContext
}

internal fun requirePlatformContext(): Context =
    checkNotNull(applicationContext) { "initPlatformContext() must be called before this is used." }
