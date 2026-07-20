plugins {
    id("uz.tarmoqda.multiplatform.library")
    id("uz.tarmoqda.compose.library")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android { namespace = "uz.tarmoqda.app.shared" }

    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(project(":core:model"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:navigation"))
            implementation(project(":feature:auth:presentation"))
            implementation(project(":feature:auth:data"))
            implementation(project(":feature:auth:domain"))
            implementation(project(":feature:profile:domain"))
            implementation(project(":feature:profile:data"))
        implementation(project(":feature:profile:presentation"))
        implementation(project(":feature:jobs:domain"))
        implementation(project(":feature:jobs:data"))
        implementation(project(":feature:jobs:presentation"))
        implementation(project(":feature:applications:domain"))
        implementation(project(":feature:applications:data"))
        implementation(project(":feature:applications:presentation"))
            implementation(project(":core:network"))
            implementation(project(":core:security"))
            implementation(project(":core:preferences"))
            implementation(project(":core:database"))
            implementation(project(":core:platform"))
            implementation(project(":feature:interviews:domain"))
            implementation(project(":feature:interviews:data"))
            implementation(project(":feature:interviews:presentation"))
            implementation(project(":feature:notifications:domain"))
            implementation(project(":feature:notifications:data"))
            implementation(project(":feature:notifications:presentation"))
            implementation(project(":feature:messaging:domain"))
            implementation(project(":feature:messaging:data"))
            implementation(project(":feature:messaging:presentation"))
            implementation(project(":feature:settings:domain"))
            implementation(project(":feature:settings:data"))
            implementation(project(":feature:settings:presentation"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.resources)
            implementation(libs.compose.material3)
            implementation(libs.navigation.compose)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.ktor.client.core)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
            // The KGP source-set dependency DSL has no platform() extension, unlike the
            // plain Android/Java dependencies {} block used in app/build.gradle.kts.
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.messaging)
            implementation(libs.firebase.crashlytics)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.resources { publicResClass = false; packageOfResClass = "uz.tarmoqda.resources" }
