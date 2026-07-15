plugins {
    id("uz.tarmoqda.multiplatform.library")
}
kotlin { sourceSets.commonMain.dependencies { implementation(project(":core:common")) }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) } }
android { namespace = "uz.tarmoqda.feature.messaging.domain" }
