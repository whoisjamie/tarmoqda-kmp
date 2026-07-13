package uz.tarmoqda.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import uz.tarmoqda.core.security.SessionInvalidationBus
import uz.tarmoqda.core.security.SessionStorage

actual fun platformHttpClient(environment: ApiEnvironment, sessionStorage: SessionStorage?, invalidationBus: SessionInvalidationBus?): HttpClient = HttpClient(Darwin) {
    configureTarmoqda(environment, sessionStorage, invalidationBus)
}
