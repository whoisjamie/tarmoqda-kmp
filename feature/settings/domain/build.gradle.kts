plugins {
    id("uz.tarmoqda.multiplatform.library")
}
kotlin { sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) } }
android { namespace = "uz.tarmoqda.feature.settings.domain" }
