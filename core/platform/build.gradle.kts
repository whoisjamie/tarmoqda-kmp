plugins {
    id("uz.tarmoqda.multiplatform.library")
}

kotlin {
    android { namespace = "uz.tarmoqda.core.platform" }
    sourceSets {
        commonMain.dependencies { implementation(libs.kotlinx.coroutines.core) }
        androidMain.dependencies {
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.appcompat)
        }
    }
}

