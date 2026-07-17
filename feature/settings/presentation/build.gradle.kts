plugins {
    id("uz.tarmoqda.multiplatform.library")
    id("uz.tarmoqda.compose.library")
}
kotlin {
    androidLibrary { namespace = "uz.tarmoqda.feature.settings.presentation" }
    sourceSets.commonMain.dependencies {
        implementation(project(":core:designsystem")); implementation(project(":feature:settings:domain"))
        implementation(libs.compose.runtime); implementation(libs.compose.foundation); implementation(libs.compose.material3); implementation(libs.compose.resources); implementation(libs.lifecycle.viewmodel)
    }
    sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) }
}
compose.resources { packageOfResClass = "uz.tarmoqda.feature.settings.resources" }
