plugins {
    id("uz.tarmoqda.multiplatform.library")
}

kotlin {
    androidLibrary { namespace = "uz.tarmoqda.core.platform" }
    sourceSets {
        commonMain.dependencies {}
        androidMain.dependencies { implementation(libs.androidx.core.ktx) }
    }
}

