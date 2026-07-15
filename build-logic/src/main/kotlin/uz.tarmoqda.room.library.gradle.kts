import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.the

plugins {
    id("com.google.devtools.ksp")
    id("androidx.room")
}

val libs: VersionCatalog = the<VersionCatalogsExtension>().named("libs")

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    add("kspAndroid", libs.findLibrary("androidx-room-compiler").get())
    add("kspIosArm64", libs.findLibrary("androidx-room-compiler").get())
    add("kspIosSimulatorArm64", libs.findLibrary("androidx-room-compiler").get())
}

