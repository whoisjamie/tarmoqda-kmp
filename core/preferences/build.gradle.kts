plugins {
    id("uz.tarmoqda.multiplatform.library")
}

kotlin {
    android { namespace = "uz.tarmoqda.core.preferences" }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
