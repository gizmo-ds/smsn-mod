# Save My Shaky Network

**English** | [简体中文](README.zh-CN.md) · [Changelog](CHANGELOG.md)

[![AFDIAN](https://img.shields.io/badge/%E7%88%B1%E5%8F%91%E7%94%B5-Gizmo-%23946ce6)](https://afdian.com/a/gizmo)
[![CurseForge Downloads](https://img.shields.io/curseforge/dt/1129397?logo=curseforge&label=CurseForge)](https://www.curseforge.com/minecraft/mc-mods/smsn)
![GitHub License](https://img.shields.io/github/license/gizmo-ds/smsn-mod?style=flat&label=License)

[![Supported Minecraft versions](https://img.shields.io/badge/Minecraft-1.18.2_|_1.19.2_|_1.20.1_|_1.21.1_|_1.21.6–1.21.8_|_1.21.11_|_26.1.2_|_26.2–26.4-43853d)](docs/building.md#targets)

Blocks unnecessary network requests from Minecraft mods to reduce startup delays, stuttering, and crashes caused by network timeouts.

[Supported mods](docs/mods.md)  
**Developer docs:** [Contributing](CONTRIBUTING.md) · [Building](docs/building.md) · [Patch rules](docs/patch-rules.md)

## Configuration

In **SMSN Settings**, use **Network Requests** to allow or block individual requests and **Quality of Life** to adjust features such as warnings and seasonal content. Expand **Unloaded Mods** to configure mods before installing them.

**Advanced · Patches** shows patch status when you open the screen. Red means a patch did not apply (hover for the reason), yellow means it is waiting for its target class, and green means it was applied, not necessarily that a request was blocked. The switches control the next launch. Disabling a patch restores the mod’s original behavior.

<details>
<summary>Why does this mod exist?</summary>

In regions where sites like Patreon or GitHub are blocked, mods such as Quark still request data from them. Failed or timed-out requests can stall or crash server startup and player logins.

My server once took nearly 10 minutes to start because of Quark, and the Quark team declined to address it—so I wrote SMSN to block these requests.

- [关于夸克模组一直尝试连接至Patreon的问题](https://www.bilibili.com/video/BV14E421u7Kt/)
- [解决Quark模组无法加载赞助者信息无限报错的问题](https://www.bilibili.com/read/cv13814407/)
- [Quark#3160](https://github.com/VazkiiMods/Quark/issues/3160)
- [Quark#3331](https://github.com/VazkiiMods/Quark/issues/3331)
- [Quark#3416](https://github.com/VazkiiMods/Quark/issues/3416)

</details>

<details>
<summary>Modrinth?</summary>

Modrinth doesn't like this mod ¯\\\_(ツ)\_/¯  
I don't think it violates [Modrinth's Content Rules](https://modrinth.com/legal/rules).

![screenshot-modrinth.png](./assets/screenshot-modrinth.png)

</details>

## FAQ

1. **Will Minecraft X.X be supported?**  
   Only current mainstream versions and versions I actively play are guaranteed.
2. **Can I include SMSN in a modpack?**  
   ✅ Yes, via [Modrinth `.mrpack`](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack) or CurseForge modpack ZIP.  
   ❌ Do not bundle the `.jar` directly.
3. **Add support for [I18nUpdateMod](https://github.com/CFPAOrg/I18nUpdateMod3)?**  
   Never. I can't make a network-dependent mod work offline—maybe God can. 😇

## License

[MIT](LICENSE)
