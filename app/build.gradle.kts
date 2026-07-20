plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// google-services.json is developer/CI-provided, not committed (see .gitignore) — apply both
// Firebase plugins only when it's present so a clean checkout without Firebase configured
// still builds. FirebasePushTokenProvider/FirebaseCrashReporter degrade to no-ops in that case;
// the Crashlytics plugin itself would fail configuration against an unconfigured project.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
    apply(plugin = libs.plugins.firebase.crashlytics.plugin.get().pluginId)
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
    // Release signing is driven by environment variables (CI decodes the keystore from a
    // secret); when they are absent the release build stays unsigned so local
    // assembleRelease keeps working without a keystore.
    val keystorePath = System.getenv("TARMOQDA_KEYSTORE_PATH")
    signingConfigs {
        if (keystorePath != null) create("release") {
            storeFile = file(keystorePath)
            storePassword = System.getenv("TARMOQDA_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("TARMOQDA_KEY_ALIAS")
            keyPassword = System.getenv("TARMOQDA_KEY_PASSWORD")
        }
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
            signingConfig = signingConfigs.findByName("release")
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
    implementation(project(":core:network"))
    implementation(project(":core:navigation"))
    implementation(project(":core:platform"))
    implementation(project(":core:security"))
    implementation(project(":feature:settings:domain"))
    implementation(project(":feature:notifications:domain"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.koin.core)
    implementation(libs.koin.android)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.crashlytics)
}
