# 1DS3J AI Core

A platform-independent Kotlin/JVM foundation for the 1DS3J assistant.

## Compatibility
- Java 17 toolchain and bytecode
- Kotlin/JVM 2.0.21
- No Android SDK dependency in the core module

## Architecture
- **CoreRuntime** — composition root and guarded access to engines.
- **ModuleRegistry** — explicit module registration and lifecycle.
- **MemoryEngine** — interface for future memory implementations.
- **PersonalityEngine** — interface for response-style guidance.
- **KnowledgeEngine** — interface for retrieving reference material.
- **PermissionPolicy** — default-deny permission boundary.

The core does not access the microphone, network, filesystem, or Android APIs.
Platform integrations must be separate and request clear user consent.

## Build and test
Requires JDK 17 and Gradle 8.10+.

```bash
gradle test
```

GitHub Actions also runs the test suite on pushes and pull requests.

## Status
This is a software foundation, not a trained language model. Model inference and concrete storage providers are future modules.
