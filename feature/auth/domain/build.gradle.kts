plugins {
    id("uz.tarmoqda.multiplatform.library")
}

kotlin {
    android { namespace = "uz.tarmoqda.feature.auth.domain" }
    sourceSets {
        commonMain.dependencies { api(project(":core:common")) }
        commonTest.dependencies { implementation(libs.kotlin.test) }
    }
}

