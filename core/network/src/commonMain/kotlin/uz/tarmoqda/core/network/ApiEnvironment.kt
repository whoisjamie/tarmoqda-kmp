package uz.tarmoqda.core.network

/**
 * Build-environment selector for the Tarmoqda backend API.
 *
 * Each variant carries its [baseUrl]. The companion [fromBuildValue] maps a
 * platform-supplied build configuration string (Android `BuildConfig`, iOS `Info.plist`)
 * to the appropriate variant. **Unknown or missing values always default to [Production]**
 * (fail-closed), so release builds never accidentally hit a dev server.
 *
 * Feature and data modules must not select environments — selection belongs exclusively
 * to the platform composition root.
 *
 * @property baseUrl root URL (including version path) for HTTP requests.
 */
enum class ApiEnvironment(val baseUrl: String) {
    Development("https://api.tarmoqda.uz/v1"),
    Staging("https://api.tarmoqda.uz/v1"),
    Production("https://api.tarmoqda.uz/v1");

    /**
     * Root URL for static assets (uploaded avatars, backgrounds, post images).
     *
     * Uploaded image endpoints return paths relative to this root (e.g. `assets/avatar/x.png`),
     * not under the `/v1` API prefix, so it is derived by stripping that suffix from [baseUrl].
     */
    val assetBaseUrl: String get() = baseUrl.removeSuffix("/v1")

    companion object {
        /** Unknown or missing release configuration fails closed to production. */
        fun fromBuildValue(value: String?): ApiEnvironment = when (value?.trim()?.lowercase()) {
            "development", "dev" -> Development
            "staging", "stage" -> Staging
            else -> Production
        }
    }
}

/** Default connect / request / socket timeout applied to every Ktor HTTP client instance. */
const val API_CONNECT_TIMEOUT_MILLIS = 30_000L

