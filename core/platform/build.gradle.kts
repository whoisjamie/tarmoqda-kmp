plugins {
    id("uz.tarmoqda.multiplatform.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {}
        androidMain.dependencies {}
    }
}

android { namespace = "uz.tarmoqda.core.platform" }

