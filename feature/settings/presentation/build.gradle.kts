plugins { alias(libs.plugins.kotlin.multiplatform); alias(libs.plugins.android.library); alias(libs.plugins.compose.multiplatform); alias(libs.plugins.compose.compiler) }
kotlin {
    androidTarget(); iosArm64(); iosSimulatorArm64()
    sourceSets.commonMain.dependencies {
        implementation(project(":core:designsystem")); implementation(project(":feature:settings:domain"))
        implementation(libs.compose.runtime); implementation(libs.compose.foundation); implementation(libs.compose.material3); implementation(libs.compose.resources); implementation(libs.lifecycle.viewmodel)
    }
    sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) }
}
android { namespace = "uz.tarmoqda.feature.settings.presentation"; compileSdk = 36; defaultConfig { minSdk = 24 } }
compose.resources { packageOfResClass = "uz.tarmoqda.feature.settings.resources" }
