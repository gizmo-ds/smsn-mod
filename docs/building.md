# Building

**English** | [简体中文](building.zh-CN.md) · [README](../README.md)

## Requirements

- **JDK 25** for the Gradle daemon (does not need to be your system default).
- Target JDKs (Adoptium 17 / 21 / 25) are downloaded automatically via Foojay when missing.

## Targets

Configure version and loader dependencies in [stonecutter.properties.yaml](../stonecutter.properties.yaml) instead of per-version `gradle.properties`.

| Minecraft | Loaders | Java |
| --- | --- | --- |
| 1.18.2, 1.19.2, 1.20.1 | Fabric, Forge | 17 |
| 1.21.1, 1.21.6–1.21.8 | Fabric, NeoForge | 21 |
| 1.21.11 | Fabric, NeoForge (experimental) | 21 |
| 26.1.2, 26.2 | Fabric, NeoForge (experimental) | 25 |

All targets bundle the same YAML patch rules; Mixin-based integrations depend on version and loader.

## Commands

Build all targets into `build/libs/<mod-version>/`:

```sh
./gradlew buildAndCollect
```

Build a single target (e.g. 1.20.1 Forge):

```sh
./gradlew :1.20.1-forge:build
```
