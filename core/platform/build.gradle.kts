plugins { alias(libs.plugins.kotlin.multiplatform); alias(libs.plugins.android.library) }
kotlin { androidTarget(); iosArm64(); iosSimulatorArm64(); sourceSets.commonMain.dependencies { }; sourceSets.androidMain.dependencies { } }
android { namespace = "uz.tarmoqda.core.platform"; compileSdk = 36; defaultConfig { minSdk = 24 } }
