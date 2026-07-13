plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
}

kotlin {
    androidTarget()
    iosArm64()
    iosSimulatorArm64()
    sourceSets {
        commonMain.dependencies { api(project(":core:common")) }
        commonTest.dependencies { implementation(libs.kotlin.test) }
    }
}

android { namespace = "uz.tarmoqda.feature.auth.domain"; compileSdk = 36; defaultConfig { minSdk = 24 } }
