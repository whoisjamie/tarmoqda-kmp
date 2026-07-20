plugins {
    id("uz.tarmoqda.multiplatform.library")
    id("uz.tarmoqda.compose.library")
}
kotlin { android { namespace = "uz.tarmoqda.feature.messaging.presentation" }; sourceSets.commonMain.dependencies { implementation(project(":core:common")); implementation(project(":core:designsystem")); implementation(project(":feature:messaging:domain")); implementation(libs.compose.runtime); implementation(libs.compose.foundation); implementation(libs.compose.material3); implementation(libs.compose.resources); implementation(libs.lifecycle.viewmodel)
        implementation(libs.koin.core)
        implementation(libs.koin.core.viewmodel); implementation(libs.kotlinx.coroutines.core); implementation(libs.kotlinx.datetime) }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test); implementation(libs.kotlinx.coroutines.test); implementation(libs.compose.ui.test) } }
compose.resources { packageOfResClass = "uz.tarmoqda.feature.messaging.resources" }
