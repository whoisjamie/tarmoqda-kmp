plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "uz.tarmoqda.app"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig {
        applicationId = "uz.tarmoqda.tarmoqda.kmp"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = 36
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
    val javaVersion = JavaVersion.toVersion(libs.versions.jvmTarget.get())
    compileOptions { sourceCompatibility = javaVersion; targetCompatibility = javaVersion }
}

dependencies {
    implementation(project(":composeApp"))
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(project(":core:network"))
    implementation(project(":core:navigation"))
    implementation(project(":core:security"))
    implementation(project(":core:preferences"))
    implementation(project(":core:database"))
    implementation(project(":core:platform"))
    implementation(project(":feature:auth:domain"))
    implementation(project(":feature:auth:data"))
    implementation(project(":feature:profile:domain"))
    implementation(project(":feature:profile:data"))
    implementation(project(":feature:jobs:domain"))
    implementation(project(":feature:jobs:data"))
    implementation(project(":feature:applications:domain"))
    implementation(project(":feature:applications:data"))
    implementation(project(":feature:interviews:domain"))
    implementation(project(":feature:interviews:data"))
    implementation(project(":feature:notifications:domain"))
    implementation(project(":feature:notifications:data"))
    implementation(project(":feature:messaging:domain"))
    implementation(project(":feature:messaging:data"))
    implementation(project(":feature:settings:domain"))
    implementation(project(":feature:settings:data"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.ktor.client.core)
}
