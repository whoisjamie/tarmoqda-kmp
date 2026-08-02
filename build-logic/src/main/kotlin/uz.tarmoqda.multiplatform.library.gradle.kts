import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.the

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

val libs: VersionCatalog = the<VersionCatalogsExtension>().named("libs")

kotlin {
    android {
        compileSdk = libs.findVersion("compileSdk").get().requiredVersion.toInt()
        minSdk = libs.findVersion("minSdk").get().requiredVersion.toInt()
        withHostTest {}
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.fromTarget(libs.findVersion("jvmTarget").get().requiredVersion))
        }
        // Works around AGP 9 / com.android.kotlin.multiplatform.library not packaging Compose
        // Multiplatform resources into the consuming app's assets (JetBrains CMP-9547).
        experimentalProperties["android.experimental.kmp.enableAndroidResources"] = true
    }
    iosArm64()
    iosSimulatorArm64()
}
