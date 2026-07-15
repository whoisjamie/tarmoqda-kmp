plugins {
    id("uz.tarmoqda.multiplatform.library")
}
kotlin { sourceSets.commonMain.dependencies { implementation(project(":core:common")); implementation(project(":core:model")); implementation(libs.kotlinx.coroutines.core) }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) } }
android { namespace = "uz.tarmoqda.feature.applications.domain" }
