plugins {
    id("uz.tarmoqda.multiplatform.library")
}
kotlin {
    android { namespace = "uz.tarmoqda.feature.settings.domain" }
    sourceSets {
        commonMain.dependencies { implementation(project(":core:common")) }
        commonTest.dependencies { implementation(libs.kotlin.test) }
    }
}
