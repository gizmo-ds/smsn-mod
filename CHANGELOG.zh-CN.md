# 更新日志

[English](CHANGELOG.md) | **简体中文**

格式参考 [Keep a Changelog](https://keepachangelog.com/en/1.1.0/)，自 2.0.0 起遵循[语义化版本](https://semver.org/lang/zh-CN/)。

自 1.2.7 起合并记录 1.20.1（Fabric/Forge）与 1.21.1（Fabric/NeoForge）发布；双分支版本链接指向 1.20.1，另见 [1.21.1 提交历史](https://github.com/gizmo-ds/smsn-mod/commits/1.21.1/)。

## [未发布][Unreleased]

## [2.1.0] - 2026-12-28

### 新增

- 新增阻止史诗战斗（Epic Fight）自动登录和在线饰品请求的选项，默认允许（[#23](https://github.com/gizmo-ds/smsn-mod/issues/23)）。
- 默认阻止锤子核心（HammerLib）启动时的盗版源检查、远程网址配置更新和在线发光皮肤查询（[#24](https://github.com/gizmo-ds/smsn-mod/issues/24)）。

### 变更

- 启动时若旧版 `smsn.json` 缺少新增配置项，会自动备份为 `smsn.json.bak` 并写入新增项的默认值。
- UnionLib 装饰品缓存补丁在 `disabledPatches` 中的 ID 改为 `unionlib:obtain_all_cosmetics`，原有禁用设置继续生效。

## [2.0.1] - 2026-12-27

### 修复

- 修复了 SMSN 警告界面（包括缺少 Cloth Config 的提示）中按钮点击无响应的问题（[#22](https://github.com/gizmo-ds/smsn-mod/issues/22)）。

## [2.0.0] - 2026-12-26

### 新增

- 新增基于 YAML 的补丁规则系统，按目标模组的字节码结构匹配补丁，提升跨版本兼容性。
- 新增对 Minecraft 1.21.11、26.1–26.1.2、26.2、26.3 和 26.4 的支持（Fabric/NeoForge）。
- 默认阻止 KubeJS 启动时的自动更新检查。
- 默认阻止粉笔（Chalk）2.0.x 内嵌的 Mortaar 下载赞助者名单（[#21](https://github.com/gizmo-ds/smsn-mod/issues/21)）。
- 展开“未加载模组”即可提前配置未安装的模组。
- 支持按模组 ID 搜索配置项。
- “高级 · 补丁”页支持按补丁 ID、模组名称或模组 ID 搜索补丁。
- `disabledMixins` 中有需要手动迁移的条目时，SMSN 会在启动时记录警告，并在进入主菜单前显示迁移提醒。
- “高级 · 补丁”页区分本次启动已应用的补丁和下次启动将启用的补丁。
- “高级 · 补丁”页用金色 `[Mixin]` 标签区分手写 Mixin 和规则补丁。
- “高级 · 补丁”页将当前版本无需应用的可选补丁标为“不适用”，并从应用统计中排除。

### 变更

- “一般”页更名为“网络请求”，“QoL”页更名为“体验优化”。
- **破坏性变更** — `disabledPatches` 取代了 `disabledMixins`，请在保存前到“高级 · 补丁”重新禁用对应补丁，保存后重启游戏。
- 迁移至 Stonecutter，所有受支持的 Minecraft 版本和加载器现共用一套源码。
- Fabric 的 1.20.1 版仅支持 Minecraft 1.20.1，1.21.1 版仅支持 Minecraft 1.21–1.21.1。
- 设置界面所需的最低 Cloth Config 版本提高至 6.3.81（1.18.2）、8.1.77（1.19.2）和 15.0.130（Fabric 1.21.1）。
- Minecraft 1.20.1：`vazkiiModsSpamLogs` 更名为 `zetaSpamLogs`，原有设置自动保留。
- Forge 1.19.2：Additional Structures 的赞助者检查设置自动迁移至 `XxRexRaptorxXModsSupporterCheck`，原有拦截行为不变。
- Tram Additions：若启动时已关闭语音合成，重新启用后需重启才能恢复连接。
- FancyToasts：致谢界面直接显示本地名单，不再联网。
- Aquamirae：禁用在线检查时使用本地缓存的纪念品数据。
- Fabric：改进对 Inventory Profiles Next 更新检查和用户追踪的拦截，涵盖手动更新检查。

### 修复

- Nitrogen 以 `nitrogen_internals` 注册时补丁不生效。
- Voidscape：阻止在线检查后查询捐赠者不再触发空指针。
- Tram Additions 关闭语音合成后不再向语音服务发送播报文本。
- 关闭 Tram Additions 语音合成不再中断列车处理。
- 游戏中切换语音合成选项后，Tram Additions 仍能在关服时保存数据。
- Exposure 在联网检查被拦截后仍能正常刷新赞助者名单。
- Quark 的“节日”设置无效时自动恢复默认值。
- 无法读取配置文件时使用默认设置启动，并保留原文件。

## [1.4.5] - 2026-09-12

### 修复

- NeoForge：[Aquamirae](https://www.curseforge.com/minecraft/mc-mods/aquamirae) > 7.2.6 检查纪念品时崩溃（[#20](https://github.com/gizmo-ds/smsn-mod/issues/20)）。

## [1.4.4] - 2026-09-12

### 新增

- NeoForge：禁用 [Aquamirae](https://www.curseforge.com/minecraft/mc-mods/aquamirae) 纪念品检查选项。

## [1.4.3] - 2026-07-09

### 新增

- Forge/NeoForge：拦截 [Iron's Lib](https://www.curseforge.com/minecraft/mc-mods/irons-lib) Patreon 检查。

## [1.4.2] - 2026-06-11

### 新增

- Forge：拦截 [ManaitaPlusGeneral](https://www.curseforge.com/minecraft/mc-mods/manaita-plus-general) 更新检查。

## [1.4.1] - 2026-04-30

### 新增

- `MixinConfigPlugin` 支持模组版本检查。

### 修复

- 与 Fancy Toasts 1.4.7 的 Mixin 冲突崩溃（[#16](https://github.com/gizmo-ds/smsn-mod/issues/16)）。

## [1.4.0] - 2026-04-12

### 新增

- Fabric/Forge/NeoForge：[Fancy Toasts](https://www.curseforge.com/minecraft/mc-mods/fancy-toasts) 仅在打开致谢界面时请求名单。
- NeoForge：[Alex's Caves (Unofficial Port)](https://www.curseforge.com/minecraft/mc-mods/alexs-caves-unofficial-port) 使用本地资源替代下载。
- NeoForge：拦截 [Voidscape](https://www.curseforge.com/minecraft/mc-mods/voidscape) 捐赠者请求。

## [1.3.9] - 2026-03-03

### 新增

- NeoForge：[Citadel](https://www.curseforge.com/minecraft/mc-mods/citadel) 使用本地资源替代下载。

## [1.3.8] - 2026-02-24

### 新增

- Forge：拦截 [Illager Revolution](https://www.curseforge.com/minecraft/mc-mods/illager-revolution) Patreon 请求。

## [1.3.7] - 2026-02-14

### 新增

- Fabric/Forge/NeoForge：禁用 [UnionLib](https://www.curseforge.com/minecraft/mc-mods/unionlib) 装饰外观并拦截支持者请求。
- Forge/NeoForge：拦截 [All The Compatibility](https://modrinth.com/mod/all-the-compatibility) 支持者请求（[#15](https://github.com/gizmo-ds/smsn-mod/issues/15)）。
- 1.21.1（Fabric）：支持 [Additional Structures](https://modrinth.com/mod/additional-structures)。
- 1.21.1（Fabric/NeoForge）：隐藏 StopModReposts 消息选项。

## [1.3.6] - 2025-12-31

### 新增

- 1.20.1（Fabric/Forge）：拦截 [Create: Steam 'n' Rails](https://www.curseforge.com/minecraft/mc-mods/create-steam-n-rails) 开发者披风请求。
- Forge/NeoForge：启用 FML 版本检查时显示警告界面。
- Fabric：启用 Mod Menu 更新检查时显示警告界面。

## [1.3.5] - 2025-12-06

### 新增

- Forge/NeoForge：屏蔽 [Zeta](https://www.curseforge.com/minecraft/mc-mods/zeta) 重复日志选项。
- Fabric/Forge/NeoForge：禁用 [Ribbits](https://www.curseforge.com/minecraft/mc-mods/ribbits) 骄傲月特效选项。

## [1.3.4] - 2025-11-18

### 新增

- Fabric/Forge/NeoForge：拦截 [Kiwi Library](https://modrinth.com/mod/kiwi) 奖励请求。
- 1.20.1（Fabric/Forge）：拦截 [Majrusz Library](https://www.curseforge.com/minecraft/mc-mods/majrusz-library) 版本检查。

## [1.3.3] - 2025-11-08

### 新增

- NeoForge：拦截 [Quark](https://www.curseforge.com/minecraft/mc-mods/quark) 贡献者名单请求。
- 1.21.1（Fabric/NeoForge）：补全缺失的模组名翻译。

## [1.3.2] - 2025-10-29

### 新增

- Forge/NeoForge：拦截 [Ars Nouveau](https://www.curseforge.com/minecraft/mc-mods/ars-nouveau) 奖励请求。
- 拦截 Immersive Portals 模组信息请求（[Fabric](https://www.curseforge.com/minecraft/mc-mods/immersive-portals-mod)、[Forge/NeoForge](https://www.curseforge.com/minecraft/mc-mods/immersive-portals-for-forge)）。
- 1.21.1（Fabric/NeoForge）：配置界面新增 Mixins 分类。

### 变更

- 1.21.1（Fabric/NeoForge）：重构配置 API。

## [1.3.1] - 2025-09-25

### 修复

- Fabric/Forge：将 Create Tram Additions 配置项 `createTramAdditionsTTL` 更正为 `createTramAdditionsTTS`。

## [1.3.0] - 2025-09-25

### 新增

- Fabric/Forge：支持单独禁用 Mixin。
- Fabric/Forge：拦截 [Create Tram Additions](https://github.com/neebooo/Create-Tram-Additions) TTS 请求。

### 移除

- Forge：移除 [Blue Archives Craft](https://www.mcmod.cn/class/20585.html) 支持（无公开下载）。

## [1.2.10] - 2025-09-02

### 新增

- Fabric/Forge/NeoForge：拦截 [TenshiLib](https://github.com/Flemmli97/TenshiLib) Patreon 请求。
- Forge/NeoForge：拦截 [Additional Structures](https://modrinth.com/mod/additional-structures) 支持者请求。

## [1.2.9] - 2025-08-31

### 新增

- Forge/NeoForge：拦截 [Hexerei](https://www.curseforge.com/minecraft/mc-mods/hexerei) 支持者请求。
- Forge：拦截 [Voidscape](https://www.curseforge.com/minecraft/mc-mods/voidscape) 捐赠者请求。

## [1.2.8-hotfix1] - 2025-08-23

### 修复

- Forge：修复 Blue Archives Craft 更新检查选项缺失的中英文标签。

## [1.2.8] - 2025-08-23

### 新增

- 1.20.1（Fabric/Forge）：新增乌克兰语翻译（[#11](https://github.com/gizmo-ds/smsn-mod/pull/11)）。
- Forge：拦截 [Blue Archives Craft](https://www.mcmod.cn/class/20585.html) 更新检查。
- Forge：降低 Quark 庆祝活动频率选项。

## [1.2.7] - 2025-08-10

### 新增

- Forge/NeoForge：拦截 [ProjectE](https://www.curseforge.com/minecraft/mc-mods/projecte) UUID 检查。
- Forge：拦截 [Botania](https://www.curseforge.com/minecraft/mc-mods/botania) 贡献者名单请求。
- 1.20.1（Fabric）：拦截 [Nitrogen](https://github.com/The-Aether-Team/Nitrogen) 支持者请求。

### 变更

- 重构配置 API（Fabric/Forge/NeoForge）。
- 1.21.1（Fabric/NeoForge）：更新未安装 Cloth Config 提示界面。

[Unreleased]: https://github.com/gizmo-ds/smsn-mod/compare/v2.1.0...HEAD
[2.1.0]: https://github.com/gizmo-ds/smsn-mod/compare/v2.0.1...v2.1.0
[2.0.1]: https://github.com/gizmo-ds/smsn-mod/compare/v2.0.0...v2.0.1
[2.0.0]: https://github.com/gizmo-ds/smsn-mod/compare/918aaeed3b6038d2b753e6de3dc77675100c5952...v2.0.0
[1.4.5]: https://github.com/gizmo-ds/smsn-mod/compare/dd22b3c0bd08f4fa08a8c85d99e22e4e9a5dcb5f...e831547f0c330bb1ee00fff87e5baacb968bae2b
[1.4.4]: https://github.com/gizmo-ds/smsn-mod/compare/163c577ae6e4daecf9649dbedab3ad7d46bd505b...dd22b3c0bd08f4fa08a8c85d99e22e4e9a5dcb5f
[1.4.3]: https://github.com/gizmo-ds/smsn-mod/compare/2156ae2603e0b4c01c0bea1a7d9c331a19f9826a...918aaeed3b6038d2b753e6de3dc77675100c5952
[1.4.2]: https://github.com/gizmo-ds/smsn-mod/compare/5e1e902fccadcf90554886aa25d8c53114ef7f6e...2156ae2603e0b4c01c0bea1a7d9c331a19f9826a
[1.4.1]: https://github.com/gizmo-ds/smsn-mod/compare/cfc1ffccfc4d06c0783f634e7368d7ed8a3ff98b...5e1e902fccadcf90554886aa25d8c53114ef7f6e
[1.4.0]: https://github.com/gizmo-ds/smsn-mod/compare/20d7e98e319c945b21a6ddf882566b8ef9a1996a...cfc1ffccfc4d06c0783f634e7368d7ed8a3ff98b
[1.3.9]: https://github.com/gizmo-ds/smsn-mod/compare/607f443dcfbede9dee7c287131f3f22da38feb89...140c30688e1d97582867c1691ea3c6c05cfb6d24
[1.3.8]: https://github.com/gizmo-ds/smsn-mod/compare/9011cbd4954d8988cbaf76d5d9e1759860df3484...20d7e98e319c945b21a6ddf882566b8ef9a1996a
[1.3.7]: https://github.com/gizmo-ds/smsn-mod/compare/89426f433531f17558eea4c29408dddafc8035f8...9011cbd4954d8988cbaf76d5d9e1759860df3484
[1.3.6]: https://github.com/gizmo-ds/smsn-mod/compare/dda4ab7eeae9cafca005c4891714e249dab1216a...89426f433531f17558eea4c29408dddafc8035f8
[1.3.5]: https://github.com/gizmo-ds/smsn-mod/compare/293e667e2ede4763ead4bf4231306ada8a2a368d...dda4ab7eeae9cafca005c4891714e249dab1216a
[1.3.4]: https://github.com/gizmo-ds/smsn-mod/compare/faeed6f2180a4792b633460b04f94571f7aae923...293e667e2ede4763ead4bf4231306ada8a2a368d
[1.3.3]: https://github.com/gizmo-ds/smsn-mod/compare/ba979d78956467f0d9e8bd51b2896e32ffb51025...9f73aedee9b4dfa0a55e618dc54bfa85962ea7db
[1.3.2]: https://github.com/gizmo-ds/smsn-mod/compare/680814e2356f95217f00887ccc16b7cca7b7b222...faeed6f2180a4792b633460b04f94571f7aae923
[1.3.1]: https://github.com/gizmo-ds/smsn-mod/compare/88244bb86a14adfbe81972a208e50c2c05c5c139...680814e2356f95217f00887ccc16b7cca7b7b222
[1.3.0]: https://github.com/gizmo-ds/smsn-mod/compare/c551f05f9ffb1a10be638079eb3b3dd88d227e95...88244bb86a14adfbe81972a208e50c2c05c5c139
[1.2.10]: https://github.com/gizmo-ds/smsn-mod/compare/78a15eb3f9e986fab4e5b8dd0d8602d67b27b3d7...c551f05f9ffb1a10be638079eb3b3dd88d227e95
[1.2.9]: https://github.com/gizmo-ds/smsn-mod/compare/a410a1f71884e28511e84c24009022d21972c3ff...78a15eb3f9e986fab4e5b8dd0d8602d67b27b3d7
[1.2.8-hotfix1]: https://github.com/gizmo-ds/smsn-mod/compare/43afd2833a7ab186c51aaa0b62808f6eb5184eab...a410a1f71884e28511e84c24009022d21972c3ff
[1.2.8]: https://github.com/gizmo-ds/smsn-mod/compare/babce36dfa767cc9693f5d39742594e4ee2396c3...43afd2833a7ab186c51aaa0b62808f6eb5184eab
[1.2.7]: https://github.com/gizmo-ds/smsn-mod/compare/6bad9922f1998f8b3bdf3f6a014c802b5d591bda...babce36dfa767cc9693f5d39742594e4ee2396c3
