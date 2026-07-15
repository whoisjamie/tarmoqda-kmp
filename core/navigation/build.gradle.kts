plugins {
    id("uz.tarmoqda.multiplatform.library")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.navigation.compose)
        }
        commonTest.dependencies { implementation(libs.kotlin.test) }
    }
}

android { namespace = "uz.tarmoqda.core.navigation" }

