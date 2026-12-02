plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.yongsik.transitwidget"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.yongsik.transitwidget"
        minSdk = 31
        targetSdk = 36
        versionCode = 3
        versionName = "0.3-favorites"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}
