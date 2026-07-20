plugins {
    id("uz.tarmoqda.multiplatform.library")
}
kotlin { android { namespace = "uz.tarmoqda.feature.notifications.domain" }; sourceSets.commonMain.dependencies { implementation(project(":core:common")); implementation(project(":core:model")); implementation(libs.kotlinx.coroutines.core) }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test); implementation(libs.kotlinx.coroutines.test) } }
