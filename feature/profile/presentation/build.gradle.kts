plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    androidTarget()
    iosArm64()
    iosSimulatorArm64()
    sourceSets.commonMain.dependencies {
        implementation(project(":core:common"))
        implementation(project(":core:designsystem"))
        implementation(project(":feature:profile:domain"))
        implementation(libs.compose.runtime)
        implementation(libs.compose.foundation)
        implementation(libs.compose.material3)
        implementation(libs.compose.resources)
        implementation(libs.compose.ui.backhandler)
        implementation(libs.lifecycle.viewmodel)
        implementation(libs.lifecycle.runtime.compose)
        implementation(libs.kotlinx.datetime)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
        implementation(libs.kotlinx.coroutines.test)
    }
}

android { namespace = "uz.tarmoqda.feature.profile.presentation"; compileSdk = 36; defaultConfig { minSdk = 24 } }
compose.resources { packageOfResClass = "uz.tarmoqda.feature.profile.resources" }
