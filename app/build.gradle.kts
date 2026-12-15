plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.shakti.autoplayer"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.shakti.autoplayer"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
