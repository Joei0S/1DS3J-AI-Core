# 1DS3J AI

1DS3J is a modular personal-assistant project with an Android-independent Kotlin/JVM core and a separate Android application.

## Compatibility
- Java 17
- Kotlin 2.0.21
- Android Gradle Plugin 8.7.3
- Gradle 8.9 for Android builds
- Android minSdk 23, compileSdk 35

## Modules
- `:core` — platform-independent runtime, module registry, engine contracts, default-deny permission policy, and hybrid model routing contracts.
- `:app` — Android launcher application that depends on the core module.

## Hybrid AI routing foundation
The core now defines:
- `LanguageModelProvider` — a provider-neutral interface for local and remote model adapters.
- `HybridAiEngine` — online-first hybrid routing with optional on-device fallback.
- `OFFLINE_ONLY` — never calls the online provider.
- `ONLINE_ONLY` — online-first; local fallback can be disabled.
- Unit tests for routing, fallback, privacy mode, and unavailable providers.

**Important:** This is routing infrastructure, not an actual AI model. A real on-device model runtime and a remote API adapter still need to be integrated. No API key is stored in the repository, and the current Android chat screen is still a UI shell.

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

## Security and privacy
The core does not access the microphone, network, filesystem, or Android APIs. Offline-only routing does not call the online provider. Any future cloud adapter must keep credentials out of source control and clearly disclose when prompts are sent online. No microphone or device-control permissions are requested by this app foundation.
