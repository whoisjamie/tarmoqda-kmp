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
        implementation(project(":core:designsystem"))
        implementation(project(":core:security"))
        implementation(project(":feature:auth:domain"))
        implementation(libs.compose.runtime)
        implementation(libs.compose.foundation)
        implementation(libs.compose.ui)
        implementation(libs.compose.material3)
        implementation(libs.compose.resources)
        implementation(libs.lifecycle.viewmodel)
        implementation(libs.lifecycle.viewmodel.compose)
        implementation(libs.lifecycle.runtime.compose)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
        implementation(libs.kotlinx.coroutines.test)
    }
}

android { namespace = "uz.tarmoqda.feature.auth.presentation"; compileSdk = 36; defaultConfig { minSdk = 24 } }
compose.resources { packageOfResClass = "uz.tarmoqda.feature.auth.resources" }
