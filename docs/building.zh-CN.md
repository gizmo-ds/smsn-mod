# 构建指南

[English](building.md) | **简体中文** · [README](../README.zh-CN.md)

## 环境要求

- **JDK 25** 用于运行 Gradle Daemon（无需设为系统默认 JDK）。
- 各目标版本所需的 Adoptium JDK（17 / 21 / 25）会在缺失时通过 Foojay 自动下载。

## 构建目标

版本和加载器依赖统一在 [stonecutter.properties.yaml](../stonecutter.properties.yaml) 中配置，不要单独创建分版本的 `gradle.properties`。

| Minecraft | 加载器 | Java |
| --- | --- | --- |
| 1.18.2, 1.19.2, 1.20.1 | Fabric, Forge | 17 |
| 1.21.1, 1.21.6–1.21.8 | Fabric, NeoForge | 21 |
| 1.21.11 | Fabric, NeoForge（实验性） | 21 |
| 26.1.2, 26.2 | Fabric, NeoForge（实验性） | 25 |

所有目标共用同一套 YAML 补丁规则；基于 Mixin 的适配随版本和加载器而定。

## 构建命令

构建所有目标并输出到 `build/libs/<mod-version>/`：

```sh
./gradlew buildAndCollect
```

构建单个目标（以 1.20.1 Forge 为例）：

```sh
./gradlew :1.20.1-forge:build
```
