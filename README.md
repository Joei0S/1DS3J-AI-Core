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

**Current online integration:** Android chat sends messages to the local Node bridge at `127.0.0.1:8787`. The Settings screen includes an API Secret Manager where a user can save, replace, test, or remove an OpenAI API key. The key is encrypted at rest with Android Keystore (AES-GCM), then sent to the local bridge per request. The bridge binds only to `127.0.0.1`, does not persist or log the submitted key, and calls the OpenAI Responses API with `store: false`. The API key is never included in source code or GitHub.

**Important:** This is not yet a full offline AI or voice assistant. The on-device model runtime, Vosk Telugu/English speech recognition, and text-to-speech still need integration.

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
The core does not access the microphone, network, filesystem, or Android APIs. API secrets are encrypted locally with Android Keystore and are sent only to the loopback bridge for online requests. Online prompts are sent to the selected provider. The bridge does not store prompts with the provider (`store: false`). API usage may incur separate provider charges. No microphone permission is requested by this update.
