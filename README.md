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

**Current online integration:** Android chat sends messages to the local Node bridge at `127.0.0.1:8787`. The Settings screen includes a provider manager for OpenAI, Google Gemini, and an optional OpenAI-compatible Cloud Gateway. Each provider has a separate API key and model setting, encrypted at rest with Android Keystore (AES-GCM). Chat now supports three modes: **Automatic** selects a configured provider based on a simple request-type rule (coding and debugging tasks prefer OpenAI; general requests prefer Gemini), **Manual** uses the provider selected in API Settings, and **All** calls every configured provider in parallel and combines successful answers while reporting partial failures. All mode may create multiple billable requests for one message, so use it only with the account owner's approval. The app sends configured provider credentials, model names, and the prompt to the local bridge for the request. The local Node bridge binds only to `127.0.0.1`, does not persist or log submitted keys, and routes OpenAI requests to the Responses API and Gemini requests to the Gemini generateContent API. The optional Cloud Gateway requires `CLOUD_GATEWAY_URL` to be configured on the trusted bridge host and must use HTTPS. Never expose the local bridge publicly or use an unauthenticated remote gateway. API keys are never included in source code or GitHub.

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
The core does not access the microphone, network, filesystem, or Android APIs. API secrets are encrypted locally with Android Keystore. Online prompts are sent to the selected provider through the configured gateway. OpenAI requests use `store: false`; Gemini and Cloud Gateway retention is governed by those services' settings and policies. API usage may incur separate provider charges. No microphone permission is requested by this update.
