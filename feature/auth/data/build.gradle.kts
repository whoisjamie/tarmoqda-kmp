plugins {
    id("uz.tarmoqda.multiplatform.library")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android { namespace = "uz.tarmoqda.feature.auth.data" }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(project(":core:network"))
            implementation(project(":core:security"))
            implementation(project(":feature:auth:domain"))
            implementation(libs.ktor.client.core)
            implementation(libs.koin.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

