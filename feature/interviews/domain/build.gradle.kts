plugins {
    id("uz.tarmoqda.multiplatform.library")
}
kotlin { android { namespace = "uz.tarmoqda.feature.interviews.domain" }; sourceSets.commonMain.dependencies { implementation(project(":core:common")); implementation(libs.kotlinx.coroutines.core) }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) } }
