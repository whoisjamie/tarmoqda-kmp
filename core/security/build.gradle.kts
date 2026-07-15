plugins {
    id("uz.tarmoqda.multiplatform.library")
}

kotlin {
    sourceSets.commonMain.dependencies { implementation(libs.kotlinx.coroutines.core) }
}

android { namespace = "uz.tarmoqda.core.security" }

