# 贡献指南

[English](CONTRIBUTING.md) | **简体中文** · [README](README.zh-CN.md) · [构建指南](docs/building.zh-CN.md) · [编写补丁规则](docs/patch-rules.zh-CN.md)

## 贡献范围

欢迎提交新模组补丁规则、模组更新修复、翻译以及 Bug 反馈。

- **定位**：拦截模组的非必要联网请求（更新检查、赞助者/Patreon 名单、遥测、装饰外观等），不影响模组核心功能。
- **优先使用规则**：尽量在 `src/main/rules/*.yaml` 编写 YAML 规则；仅在规则无法表达时才使用 Mixin。
- **不要提交模组 JAR**：切勿将第三方模组的 `.jar` 文件提交到仓库。

## 新增或更新模组支持

1. **挑选模组 JAR** — 优先使用对应 Minecraft 版本在 CurseForge 上下载量最多的版本；若未在 CurseForge 发布，则选择 Modrinth 版本。
2. **生成并编写规则** — 运行 `inspectMod`，完善 `src/main/rules/<modId>.yaml` 并在 `sources` 中记录分析的 JAR。规则语法、参数和动作见[编写补丁规则](docs/patch-rules.zh-CN.md)。
3. **补全配置与语言文件** — 按需添加配置项，并更新 `src/main/resources/assets/smsn/lang/`（`en_us.json`、`zh_cn.json`）。`zh_cn.json` 中的模组简体中文名（`smsn.mod.<id>`）优先从 [HMCL `mod.csv`](https://raw.githubusercontent.com/HMCL-dev/HMCL/main/HMCL/src/main/resources/assets/addon/mod.csv) 获取。
4. **更新支持列表** — 在 [docs/mods.yaml](docs/mods.yaml) 按主模组 ID 维护项目链接和双语说明（不要重复登记别名），然后运行 `generateModDocs`。

## 提交 PR 前的检查

在仓库根目录运行：

```sh
./gradlew validateRules
./gradlew verifyRules -Pplatform=1.20.1-forge -PmodJar=/path/to/Mod.jar
./gradlew generateModDocs validateModDocs
```

如果修改了 Java 代码或构建配置，请同时运行测试并确认构建通过（见[构建指南](docs/building.zh-CN.md)）：

```sh
./gradlew test
```

## 翻译

参考 `src/main/resources/assets/smsn/lang/en_us.json` 编辑或新增对应语言文件。

## AI 辅助贡献

- 接受 AI 辅助的贡献。
- 提交 AI 生成的代码前，提交者必须充分理解并亲自审查，且对提交的代码负全部责任。
- **禁止 AI 署名的 `Co-Authored-By`**：不允许任何 `Co-Authored-By` 指向 AI 产品或厂商的 commit（不免费给 AI 厂商打广告）。

## Issue 与 PR 规范

- **Issue / 模组适配请求**：附上模组主页链接（CurseForge/Modrinth）、具体模组版本、Minecraft 版本与加载器，以及日志或崩溃报告（推荐通过 [mclo.gs](https://mclo.gs/) 提供）。
- **重大变更或破坏性更新**：提交 PR 前必须先开 Issue 充分讨论。
- **Commit 信息**：尽量遵循[约定式提交](https://www.conventionalcommits.org/zh-hans/)。
- **PR 说明**：简述已通过 `verifyRules` 或游戏内验证的模组版本与加载器。
