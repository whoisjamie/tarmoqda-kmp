plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    androidTarget()
    iosArm64()
    iosSimulatorArm64()
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.navigation.compose)
        }
        commonTest.dependencies { implementation(libs.kotlin.test) }
    }
}

android { namespace = "uz.tarmoqda.core.navigation"; compileSdk = 36; defaultConfig { minSdk = 24 } }
