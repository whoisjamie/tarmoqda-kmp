plugins {
    id("uz.tarmoqda.multiplatform.library")
    id("uz.tarmoqda.compose.library")
}

kotlin {
    android {
        namespace = "uz.tarmoqda.feature.auth.presentation"
        compilations.withType(
            com.android.build.api.dsl.KotlinMultiplatformAndroidHostTestCompilation::class.java,
        ) {
            isIncludeAndroidResources = true
        }
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            animationsDisabled = true
        }
    }
    sourceSets.commonMain.dependencies {
        implementation(project(":core:designsystem"))
        implementation(project(":core:security"))
        implementation(project(":feature:auth:domain"))
        implementation(libs.compose.runtime)
        implementation(libs.compose.foundation)
        implementation(libs.compose.ui)
        implementation(libs.compose.material3)
        implementation(libs.compose.resources)
        implementation(libs.lifecycle.viewmodel)
        implementation(libs.koin.core)
        implementation(libs.koin.core.viewmodel)
        implementation(libs.lifecycle.viewmodel.compose)
        implementation(libs.lifecycle.runtime.compose)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
        implementation(libs.kotlinx.coroutines.test)
    }
    sourceSets.androidHostTest.dependencies {
        implementation(libs.compose.ui.test.junit4)
        implementation(libs.androidx.compose.ui.test.manifest)
        implementation(libs.robolectric)
    }
    sourceSets.named("androidDeviceTest") {
        dependencies {
            implementation(libs.compose.ui.test.junit4)
            implementation(libs.androidx.compose.ui.test.manifest)
            implementation(libs.androidx.test.runner)
            implementation(libs.androidx.test.ext.junit)
            implementation(libs.androidx.test.espresso.core)
            implementation(libs.androidx.core.ktx)
        }
    }
    sourceSets.iosSimulatorArm64Test.dependencies {
        implementation(libs.compose.ui.test)
    }
}

compose.resources { packageOfResClass = "uz.tarmoqda.feature.auth.resources" }
