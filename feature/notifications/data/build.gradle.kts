plugins {
    id("uz.tarmoqda.multiplatform.library")
    alias(libs.plugins.kotlin.serialization)
}
kotlin { android { namespace = "uz.tarmoqda.feature.notifications.data" }; sourceSets.commonMain.dependencies { implementation(project(":core:common")); implementation(project(":core:model")); implementation(project(":core:database")); implementation(project(":feature:notifications:domain")); implementation(libs.ktor.client.core)
            implementation(libs.koin.core); implementation(libs.kotlinx.serialization.json) }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test); implementation(libs.kotlinx.coroutines.test); implementation(libs.ktor.client.mock); implementation(libs.ktor.client.content.negotiation); implementation(libs.ktor.serialization.json) } }
