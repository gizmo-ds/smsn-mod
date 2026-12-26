# Save My Shaky Network

[English](README.md) | **简体中文** · [更新日志](CHANGELOG.zh-CN.md)

[![AFDIAN](https://img.shields.io/badge/%E7%88%B1%E5%8F%91%E7%94%B5-Gizmo-%23946ce6)](https://afdian.com/a/gizmo)
[![CurseForge Downloads](https://img.shields.io/curseforge/dt/1129397?logo=curseforge&label=CurseForge)](https://www.curseforge.com/minecraft/mc-mods/smsn)
![GitHub License](https://img.shields.io/github/license/gizmo-ds/smsn-mod?style=flat&label=License)

[![支持的 Minecraft 版本](https://img.shields.io/badge/Minecraft-1.18.2_|_1.19.2_|_1.20.1_|_1.21.1_|_1.21.6–1.21.8_|_1.21.11_|_26.1.2_|_26.2–26.4-43853d)](docs/building.zh-CN.md#构建目标)

拦截 Minecraft 模组的非必要联网请求，减少因网络超时引起的启动缓慢、卡顿或崩溃。

[支持的模组](docs/mods.zh-CN.md)  
**开发文档：** [贡献指南](CONTRIBUTING.zh-CN.md) · [构建指南](docs/building.zh-CN.md) · [编写补丁规则](docs/patch-rules.zh-CN.md)

## 配置

在 **SMSN 设置** 中，进入 **网络请求** 逐项允许或拦截请求，或进入 **体验优化** 调整警告提示、节日内容等。展开 **未加载模组** 可提前配置尚未安装的模组。

**高级 · 补丁** 显示打开页面时的应用状态。红色表示补丁未应用，悬停可查看原因；黄色表示仍在等待目标类加载。绿色表示补丁已注入，不代表已拦截请求。开关控制下次启动的配置，禁用补丁会恢复模组原有的行为。

<details>
<summary>为什么要做这个模组？</summary>

在 Patreon、GitHub 等网站无法直连的地区，夸克（Quark）等模组仍会向它们发起请求，超时或失败会导致开服、进服卡顿甚至崩溃。

我的服务器曾因夸克每次启动耗时近 10 分钟，而夸克作者拒绝处理，于是就写了这个模组来拦截这类请求。

- [关于夸克模组一直尝试连接至Patreon的问题](https://www.bilibili.com/video/BV14E421u7Kt/)
- [解决Quark模组无法加载赞助者信息无限报错的问题](https://www.bilibili.com/read/cv13814407/)
- [Quark#3160](https://github.com/VazkiiMods/Quark/issues/3160)
- [Quark#3331](https://github.com/VazkiiMods/Quark/issues/3331)
- [Quark#3416](https://github.com/VazkiiMods/Quark/issues/3416)

</details>

<details>
<summary>Modrinth 呢？</summary>

Modrinth 不喜欢这个模组 ¯\\\_(ツ)\_/¯  
我不认为它违反了 [Modrinth 内容规则](https://modrinth.com/legal/rules)。

![screenshot-modrinth.png](./assets/screenshot-modrinth.png)

</details>

## 常见问题

1. **会支持某某版本吗？**  
   仅保证维护当前主流版本和作者常玩的版本。
2. **可以加入整合包吗？**  
   ✅ 可以，请使用 [Modrinth `.mrpack`](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack) 或 CurseForge 整合包 ZIP。  
   ❌ 请勿直接打包 `.jar` 文件。
3. **能适配 [I18nUpdateMod](https://github.com/CFPAOrg/I18nUpdateMod3) 吗？**  
   不会。没法让必须联网的模组断网工作，也许上帝可以。😇

## 许可证

[MIT](LICENSE)
