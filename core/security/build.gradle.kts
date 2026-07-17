plugins {
    id("uz.tarmoqda.multiplatform.library")
}

kotlin {
    android { namespace = "uz.tarmoqda.core.security" }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

