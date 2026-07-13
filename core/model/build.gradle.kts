plugins { alias(libs.plugins.kotlin.multiplatform); alias(libs.plugins.android.library) }

kotlin {
    androidTarget()
    iosArm64()
    iosSimulatorArm64()
}

android { namespace = "uz.tarmoqda.core.model"; compileSdk = 36; defaultConfig { minSdk = 24 } }
