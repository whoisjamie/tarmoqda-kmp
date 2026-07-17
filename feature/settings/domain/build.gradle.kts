plugins {
    id("uz.tarmoqda.multiplatform.library")
}
kotlin { androidLibrary { namespace = "uz.tarmoqda.feature.settings.domain" }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) } }
