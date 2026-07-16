plugins {
    id("uz.tarmoqda.multiplatform.library")
    id("uz.tarmoqda.room.library")
}

kotlin {
    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }
    sourceSets {
        commonMain.dependencies {
            api(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.kotlinx.coroutines.core)
            implementation(project(":core:common"))
        }
    }
}

android { namespace = "uz.tarmoqda.core.database" }

