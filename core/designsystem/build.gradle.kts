plugins {
    id("uz.tarmoqda.multiplatform.library")
    id("uz.tarmoqda.compose.library")
}

kotlin {
    android {
        namespace = "uz.tarmoqda.core.designsystem"
        // Required by the Robolectric component tests below: this is what packages the
        // ui-test-manifest that supplies the host ComponentActivity, not only compose resources.
        compilations.withType(com.android.build.api.dsl.KotlinMultiplatformAndroidHostTestCompilation::class.java) {
            isIncludeAndroidResources = true
        }
    }
    sourceSets.commonMain.dependencies {
        implementation(libs.compose.runtime)
        implementation(libs.compose.foundation)
        implementation(libs.compose.ui)
        implementation(libs.compose.material3)
        implementation(libs.compose.material.icons.core)
        implementation(libs.navigationevent.compose)
    }
    sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) }
    sourceSets.androidHostTest.dependencies {
        implementation(libs.compose.ui.test.junit4)
        implementation(libs.androidx.compose.ui.test.manifest)
        implementation(libs.robolectric)
    }
}
