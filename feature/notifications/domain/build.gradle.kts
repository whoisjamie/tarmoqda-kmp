plugins {
    id("uz.tarmoqda.multiplatform.library")
}
kotlin { androidLibrary { namespace = "uz.tarmoqda.feature.notifications.domain" }; sourceSets.commonMain.dependencies { implementation(project(":core:common")); implementation(project(":core:model")) }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) } }
