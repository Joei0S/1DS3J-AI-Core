plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.joesiri.oneds3j.app"
    compileSdk = 35

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        val backendUrl = providers.gradleProperty("AI_BACKEND_URL")
            .orElse("http://127.0.0.1:8787/chat")
            .get()
        buildConfigField("String", "AI_BACKEND_URL", "\"$backendUrl\"")

        applicationId = "com.joesiri.oneds3j"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "0.3.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(project(":core"))
}
