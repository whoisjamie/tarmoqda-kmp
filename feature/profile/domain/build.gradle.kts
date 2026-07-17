plugins {
    id("uz.tarmoqda.multiplatform.library")
}

kotlin {
    androidLibrary { namespace = "uz.tarmoqda.feature.profile.domain" }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies { implementation(libs.kotlin.test) }
    }
}

