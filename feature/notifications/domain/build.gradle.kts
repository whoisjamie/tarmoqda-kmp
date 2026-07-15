plugins {
    id("uz.tarmoqda.multiplatform.library")
}
kotlin { sourceSets.commonMain.dependencies { implementation(project(":core:common")); implementation(project(":core:model")) }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) } }
android { namespace = "uz.tarmoqda.feature.notifications.domain" }
