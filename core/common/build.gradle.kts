plugins {
    id("uz.tarmoqda.multiplatform.library")
}

kotlin {
    sourceSets.commonMain.dependencies { implementation(libs.kotlinx.coroutines.core) }
    sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) }
}

android { namespace = "uz.tarmoqda.core.common" }

