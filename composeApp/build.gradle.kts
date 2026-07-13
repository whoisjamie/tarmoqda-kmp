plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    androidTarget { compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
    iosArm64()
    iosSimulatorArm64()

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
            implementation(project(":feature:settings:presentation"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.resources)
            implementation(libs.compose.material3)
            implementation(libs.navigation.compose)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.koin.core)
            implementation(libs.ktor.client.core)
        }
        androidMain.dependencies { implementation(libs.androidx.activity.compose) }
    }
}

android {
    namespace = "uz.tarmoqda.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "uz.tarmoqda.tarmoqda.kmp"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    buildTypes {
        debug {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            buildConfigField("String", "API_ENVIRONMENT", "\"development\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            buildConfigField("String", "API_ENVIRONMENT", "\"production\"")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    packaging.resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}

compose.resources { publicResClass = false; packageOfResClass = "uz.tarmoqda.resources" }
