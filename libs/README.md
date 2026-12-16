# Prebuilt Libraries / 预编译库

**Product / 产品** iLens

> **CONFIDENTIAL / 保密**
>
> **EN** This document contains SOTECH's confidential information and is intended only for designated recipients or companies. Forwarding without SOTECH's consent is strictly prohibited.
>
> **中文** 本文档包含 SOTECH 的保密信息，仅供指定接收方或公司使用。未经 SOTECH 同意，严禁转发。

**EN** — This package ships the native libraries that the demo project already uses: the Opus codec libraries loaded by the `opus` module, plus the Gradle wrapper jar and build tooling carried by the project. The Opus libraries are consumed by the module's CMake build; nothing here needs to be linked by hand.

**中文** — 本包附带演示工程已在使用的原生库：`opus` 模块加载的 Opus 编解码库，以及工程自带的 Gradle Wrapper jar 与构建工具库。Opus 库由模块的 CMake 构建消费，无需手工链接。

## Inventory / 清单

| File / 文件 | Format / 格式 | Target / 目标平台 | Architecture / 架构 | Notes / 说明 |
|---|---|---|---|---|
| `src/opus/src/main/cpp/lib/<abi>/libopus.so` | .so | Android (API 26+) | arm64-v8a, armeabi-v7a, x86, x86_64 | Opus decoder / Opus 解码器 |
| `src/opus/src/main/cpp/lib/<abi>/libopusenc.so` | .so | Android (API 26+) | arm64-v8a, armeabi-v7a, x86, x86_64 | Opus encoder / Opus 编码器 |
| `libs/gradle/wrapper/gradle-wrapper.jar` | .jar | JVM | any | Gradle Wrapper used by `src/gradlew` |
| `libs/lisbondemo/android/FakeDependency.jar` | .jar | JVM | any | Test stub kept by the project / 工程保留的测试桩 |

**EN** — The remaining `.so` files under `libs/lisbondemo/native/` are Gradle build tooling for Linux amd64 hosts; they are not part of the glasses integration and can be ignored unless you build the project on Linux.

**中文** — `libs/lisbondemo/native/` 下的其余 `.so` 文件是面向 Linux amd64 主机的 Gradle 构建工具库；与眼镜集成无关，除非在 Linux 上编译工程，否则可忽略。

## Linking notes / 链接说明

**EN** — The Opus libraries are packaged inside the `opus` Android library module and loaded through its CMake build; the demo app depends on `:opus` through Gradle, so no manual link flags are needed. The audio transfer feature (`docs/api-reference.md`, audio-transfer characteristic) uses Opus-encoded audio.

**中文** — Opus 库打包在 `opus` Android 库模块内，经其 CMake 构建加载；演示应用通过 Gradle 依赖 `:opus`，无需手工链接参数。音频传输功能（`docs/api-reference.md` 的音频传输特征）使用 Opus 编码的音频。
