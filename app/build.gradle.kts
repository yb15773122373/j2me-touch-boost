plugins {
    id("com.android.application")
}

android {
    namespace = "com.touchboost.j2me"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.touchboost.j2me"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
}

dependencies {
    implementation(project(":j2me-core"))
}
