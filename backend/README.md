# 1DS3J local OpenAI bridge

This small Node.js server keeps the OpenAI API key outside the Android APK and outside the Git repository. It binds only to `127.0.0.1`, so it is intended for local testing on the same Android phone.

## Requirements

- Node.js 18 or newer
- An OpenAI API key configured by the account owner with appropriate adult/guardian oversight
- An API model enabled for that API project

API usage is billed separately from ChatGPT. Do not enable paid usage or add billing without the account owner's approval. Never paste an API key into ChatGPT, GitHub, Android source code, screenshots, or app settings.

## Configure in Termux

Set `OPENAI_API_KEY` and `OPENAI_MODEL` as environment variables in the Termux session that will run the bridge. Do not save the key in this repository.

Example variable names (the values must be supplied privately by the account owner):

```sh
export OPENAI_API_KEY='YOUR_KEY_SET_PRIVATELY'
export OPENAI_MODEL='YOUR_ENABLED_MODEL'
node backend/server.mjs
```

The server listens only on `127.0.0.1:8787`. Keep this local-only server off public networks. It has a small per-process request limit, but that is not a replacement for production authentication.

## Check the bridge

Open this address in a browser on the same phone:

```
http://127.0.0.1:8787/health
```

A successful response is JSON with `"status":"ok"`.

## Android app

The Android app is configured to call:

```
http://127.0.0.1:8787/chat
```

The bridge uses the OpenAI Responses API and returns only the generated text to the app. It does not store conversation state or request content.

For a hosted deployment, do not expose this unauthenticated local prototype publicly. Use HTTPS, user authentication, request limits, and server-side secret storage first.
