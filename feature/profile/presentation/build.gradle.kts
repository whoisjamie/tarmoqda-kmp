plugins {
    id("uz.tarmoqda.multiplatform.library")
    id("uz.tarmoqda.compose.library")
}

kotlin {
    android { namespace = "uz.tarmoqda.feature.profile.presentation" }
    sourceSets.commonMain.dependencies {
        implementation(project(":core:common"))
        implementation(project(":core:designsystem"))
        implementation(project(":feature:profile:domain"))
        implementation(libs.compose.runtime)
        implementation(libs.compose.foundation)
        implementation(libs.compose.material3)
        implementation(libs.compose.material.icons.core)
        implementation(libs.compose.resources)
        implementation(libs.lifecycle.viewmodel); implementation(libs.lifecycle.viewmodel.savedstate)
        implementation(libs.koin.core)
        implementation(libs.koin.core.viewmodel)
        implementation(libs.lifecycle.runtime.compose)
        implementation(libs.kotlinx.datetime)
        implementation(libs.coil.compose)
        implementation(libs.coil.network.ktor3)
        implementation(libs.calf.file.picker)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
        implementation(libs.kotlinx.coroutines.test)
    }
}

compose.resources { packageOfResClass = "uz.tarmoqda.feature.profile.resources" }
