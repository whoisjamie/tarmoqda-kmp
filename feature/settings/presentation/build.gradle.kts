plugins {
    id("uz.tarmoqda.multiplatform.library")
    id("uz.tarmoqda.compose.library")
}
kotlin {
    android { namespace = "uz.tarmoqda.feature.settings.presentation" }
    sourceSets.commonMain.dependencies {
        implementation(project(":core:common")); implementation(project(":core:designsystem")); implementation(project(":core:preferences")); implementation(project(":core:platform")); implementation(project(":feature:settings:domain"))
        implementation(libs.compose.runtime); implementation(libs.compose.foundation); implementation(libs.compose.material3); implementation(libs.compose.material.icons.core); implementation(libs.compose.resources); implementation(libs.lifecycle.viewmodel)
        implementation(libs.koin.core)
        implementation(libs.koin.core.viewmodel)
    }
    sourceSets.commonTest.dependencies { implementation(libs.kotlin.test); implementation(libs.kotlinx.coroutines.test) }
}
compose.resources { packageOfResClass = "uz.tarmoqda.feature.settings.resources" }
