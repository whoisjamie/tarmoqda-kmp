plugins {
    id("uz.tarmoqda.multiplatform.library")
    id("uz.tarmoqda.compose.library")
}

kotlin {
    android { namespace = "uz.tarmoqda.core.designsystem" }
    sourceSets.commonMain.dependencies {
        implementation(libs.compose.runtime)
        implementation(libs.compose.foundation)
        implementation(libs.compose.ui)
        implementation(libs.compose.material3)
        implementation(libs.compose.material.icons.core)
        implementation(libs.navigationevent.compose)
    }
}
