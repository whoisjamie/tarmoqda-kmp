plugins {
    id("uz.tarmoqda.multiplatform.library")
}

kotlin {
    androidLibrary { namespace = "uz.tarmoqda.core.common" }
    sourceSets.commonMain.dependencies { implementation(libs.kotlinx.coroutines.core) }
    sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) }
}

