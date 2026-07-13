plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
}

kotlin {
    androidTarget()
    iosArm64()
    iosSimulatorArm64()
    sourceSets.commonMain.dependencies { implementation(libs.kotlinx.coroutines.core) }
    sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) }
}

android { namespace = "uz.tarmoqda.core.common"; compileSdk = 36; defaultConfig { minSdk = 24 } }
