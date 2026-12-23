import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// 서버 주소는 공개 저장소에 두지 않는다. android/local.properties(커밋 제외)에 transit.server=https://... 로 적는다.
val serverUrl: String = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}.getProperty("transit.server") ?: error("android/local.properties에 transit.server=<서버 주소>를 추가하세요")

android {
    namespace = "com.yongsik.transitwidget"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.yongsik.transitwidget"
        minSdk = 31
        targetSdk = 36
        versionCode = 6
        versionName = "0.6"
        buildConfigField("String", "SERVER", "\"$serverUrl\"")
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}
