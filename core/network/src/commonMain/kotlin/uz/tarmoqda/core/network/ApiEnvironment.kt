package uz.tarmoqda.core.network

enum class ApiEnvironment(val baseUrl: String) {
    Development("https://api.tarmoqda.uz/v1"),
    Staging("https://api.tarmoqda.uz/v1"),
    Production("https://api.tarmoqda.uz/v1");

    companion object {
        /** Unknown or missing release configuration fails closed to production. */
        fun fromBuildValue(value: String?): ApiEnvironment = when (value?.trim()?.lowercase()) {
            "development", "dev" -> Development
            "staging", "stage" -> Staging
            else -> Production
        }
    }
}

const val API_CONNECT_TIMEOUT_MILLIS = 30_000L
