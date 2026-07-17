plugins {
    id("uz.tarmoqda.multiplatform.library")
}
kotlin { androidLibrary { namespace = "uz.tarmoqda.feature.jobs.domain" }; sourceSets.commonMain.dependencies { implementation(project(":core:common")); implementation(project(":core:model")); implementation(libs.kotlinx.coroutines.core) }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) } }
