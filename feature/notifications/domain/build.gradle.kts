plugins { alias(libs.plugins.kotlin.multiplatform); alias(libs.plugins.android.library) }
kotlin { androidTarget(); iosArm64(); iosSimulatorArm64(); sourceSets.commonMain.dependencies { implementation(project(":core:common")); implementation(project(":core:model")) }; sourceSets.commonTest.dependencies { implementation(libs.kotlin.test) } }
android { namespace = "uz.tarmoqda.feature.notifications.domain"; compileSdk = 36; defaultConfig { minSdk = 24 } }
