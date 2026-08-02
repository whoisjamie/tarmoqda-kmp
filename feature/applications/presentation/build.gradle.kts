plugins {
    id("uz.tarmoqda.multiplatform.library")
    id("uz.tarmoqda.compose.library")
}
kotlin { android { namespace = "uz.tarmoqda.feature.applications.presentation"; compilations.withType(com.android.build.api.dsl.KotlinMultiplatformAndroidHostTestCompilation::class.java) { isIncludeAndroidResources = true } }; sourceSets.commonMain.dependencies { implementation(project(":core:common")); implementation(project(":core:model")); implementation(project(":core:designsystem")); implementation(project(":feature:applications:domain")); implementation(libs.compose.runtime); implementation(libs.compose.foundation); implementation(libs.compose.material3); implementation(libs.compose.resources); implementation(libs.lifecycle.viewmodel); implementation(libs.lifecycle.viewmodel.savedstate)
        implementation(libs.koin.core)
        implementation(libs.koin.core.viewmodel); implementation(libs.lifecycle.runtime.compose) }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test); implementation(libs.kotlinx.coroutines.test) }; sourceSets.androidHostTest.dependencies { implementation(libs.compose.ui.test.junit4); implementation(libs.androidx.compose.ui.test.manifest); implementation(libs.robolectric) }; sourceSets.iosSimulatorArm64Test.dependencies { implementation(libs.compose.ui.test) } }
compose.resources { packageOfResClass = "uz.tarmoqda.feature.applications.resources" }
