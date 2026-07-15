plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.library")
}

kotlin {
    androidTarget()
    iosArm64()
    iosSimulatorArm64()
}

android {
    compileSdk = 36
    defaultConfig {
        minSdk = 24
    }
}
