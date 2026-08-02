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

val versionCodeInput = providers.environmentVariable("TARMOQDA_VERSION_CODE").orNull
val appVersionCode = when {
    versionCodeInput == null -> 1
    versionCodeInput.toIntOrNull()?.let { it in 1..2_100_000_000 } == true ->
        versionCodeInput.toInt()
    else -> error("TARMOQDA_VERSION_CODE must be an integer from 1 to 2100000000.")
}

val versionNameInput = providers.environmentVariable("TARMOQDA_VERSION_NAME").orNull
val versionNamePattern = Regex("""\d+\.\d+\.\d+(?:-[0-9A-Za-z]+(?:[.-][0-9A-Za-z]+)*)?""")
val appVersionName = when {
    versionNameInput == null -> "0.1.0"
    versionNamePattern.matches(versionNameInput) -> versionNameInput
    else -> error("TARMOQDA_VERSION_NAME must be a semantic version such as 1.2.3 or 1.2.3-rc.1.")
}

val signingEnvironment = mapOf(
    "TARMOQDA_KEYSTORE_PATH" to providers.environmentVariable("TARMOQDA_KEYSTORE_PATH").orNull,
    "TARMOQDA_KEYSTORE_PASSWORD" to providers.environmentVariable("TARMOQDA_KEYSTORE_PASSWORD").orNull,
    "TARMOQDA_KEY_ALIAS" to providers.environmentVariable("TARMOQDA_KEY_ALIAS").orNull,
    "TARMOQDA_KEY_PASSWORD" to providers.environmentVariable("TARMOQDA_KEY_PASSWORD").orNull,
)
val configuredSigningValues = signingEnvironment.filterValues { !it.isNullOrBlank() }
check(configuredSigningValues.isEmpty() || configuredSigningValues.size == signingEnvironment.size) {
    val missing = signingEnvironment.filterValues { it.isNullOrBlank() }.keys.sorted().joinToString()
    "Release signing is partially configured. Missing: $missing"
}
val keystorePath = signingEnvironment.getValue("TARMOQDA_KEYSTORE_PATH")
if (keystorePath != null) {
    check(file(keystorePath).isFile) {
        "TARMOQDA_KEYSTORE_PATH does not point to a readable file."
    }
}

android {
    namespace = "uz.tarmoqda.app"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig {
        applicationId = "uz.tarmoqda.tarmoqda.kmp"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
    }
    // Local release builds remain unsigned when no signing variables are supplied. Any partial
    // signing configuration fails during Gradle configuration instead of producing an artifact
    // with ambiguous signing state.
    signingConfigs {
        if (keystorePath != null) create("release") {
            storeFile = file(keystorePath)
            storePassword = signingEnvironment.getValue("TARMOQDA_KEYSTORE_PASSWORD")
            keyAlias = signingEnvironment.getValue("TARMOQDA_KEY_ALIAS")
            keyPassword = signingEnvironment.getValue("TARMOQDA_KEY_PASSWORD")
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
    testImplementation(libs.androidx.test.ext.junit)
}
