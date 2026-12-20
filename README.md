# 1DS3J AI

1DS3J is a modular personal-assistant project with an Android-independent Kotlin/JVM core and a separate Android application.

## Compatibility
- Java 17
- Kotlin 2.0.21
- Android Gradle Plugin 8.7.3
- Gradle 8.9 for Android builds
- Android minSdk 23, compileSdk 35

## Modules
- `:core` — platform-independent runtime, module registry, engine contracts, and default-deny permission policy.
- `:app` — Android launcher application that depends on the core module.

## Build and test

With JDK 17, Android SDK 35, and Gradle 8.9 installed:

```bash
gradle :core:test
gradle :app:assembleDebug
```

The debug APK is generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions builds the APK and uploads it as an artifact named `1DS3J-debug-apk`. Open the repository's Actions tab, select the latest **1DS3J Android APK** run, and download the artifact.

## Current capability status
The Android app is an installable foundation and is connected to the Kotlin core. Its current message screen is a UI shell; it does not yet run a language model. Intelligent responses require a model provider to be integrated and tested in a later phase. Memory, personality, and knowledge are currently extension contracts, not complete persistent implementations.

The core itself does not access the microphone, network, filesystem, or Android APIs. No microphone or device-control permissions are requested by this initial app.
