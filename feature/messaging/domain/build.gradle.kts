plugins {
    id("uz.tarmoqda.multiplatform.library")
}
kotlin { androidLibrary { namespace = "uz.tarmoqda.feature.messaging.domain" }; sourceSets.commonMain.dependencies { implementation(project(":core:common")) }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) } }
