plugins {
    id("uz.tarmoqda.multiplatform.library")
    id("uz.tarmoqda.compose.library")
}
kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:designsystem")); implementation(project(":feature:settings:domain"))
        implementation(libs.compose.runtime); implementation(libs.compose.foundation); implementation(libs.compose.material3); implementation(libs.compose.resources); implementation(libs.lifecycle.viewmodel)
    }
    sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) }
}
android { namespace = "uz.tarmoqda.feature.settings.presentation" }
compose.resources { packageOfResClass = "uz.tarmoqda.feature.settings.resources" }
