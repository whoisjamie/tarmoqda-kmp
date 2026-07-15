plugins {
    id("uz.tarmoqda.multiplatform.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies { api(project(":core:common")) }
        commonTest.dependencies { implementation(libs.kotlin.test) }
    }
}

android { namespace = "uz.tarmoqda.feature.auth.domain" }
