# Save My Shaky Network

## Building with Stonecutter

Run Gradle with JDK 25 (or use the Gradle toolchain, which provisions JDKs 17, 21, and 25 automatically). Version and loader dependencies live in `stonecutter.properties.yaml`; do not add per-version `gradle.properties` files. Run `./gradlew buildAndCollect` to build and collect all jars into `build/libs/<mod-version>/`, or `./gradlew :1.20.1-forge:build` for a single jar.

| Minecraft | Loaders | Java |
| --- | --- | --- |
| 1.20.1 | Fabric, Forge | 17 |
| 1.21.1 | Fabric, NeoForge | 21 |
| 1.21.11 | Fabric, NeoForge (experimental, limited integrations) | 21 |
| 26.1.2, 26.2 | Fabric, NeoForge (experimental, limited integrations) | 25 |

The feature list below describes 1.20.1. See [1.20.1](docs/mods-1.20.1.csv) and [1.21.1](docs/mods-1.21.1.csv) for the per-version lists.

The experimental builds share integrations for FancyToasts, Inventory Profiles Next, Iris, Kiwi, M.R.U (before 1.0.30), Supplementaries, XaeroLib, Xaero's Minimap and World Map. NeoForge also targets Placebo and Titanium. Not every mod is available for every game version and loader.

[![AFDIAN](https://img.shields.io/badge/%E7%88%B1%E5%8F%91%E7%94%B5-Gizmo-%23946ce6)](https://afdian.com/a/gizmo)
[![CurseForge Downloads](https://img.shields.io/curseforge/dt/1129397?logo=curseforge&label=CurseForge)](https://www.curseforge.com/minecraft/mc-mods/smsn)
![GitHub License](https://img.shields.io/github/license/gizmo-ds/smsn-mod?style=flat&label=License)

Block common mods from connecting to the internet without affecting the mods' functionality, preventing slow loading or
game crashes caused by network issues.

## Working with patch rules

Run from the repository root. The input JAR is read as data, never added to the game or tool classpath.

```sh
./gradlew inspectMod -PmodJar=/path/to/Placebo.jar
./gradlew validateRules
./gradlew verifyRules -Pplatform=1.20.1-forge -PmodJar=/path/to/Placebo.jar
```

- `inspectMod` writes `report.txt` and, if candidates exist, `<modId>.json` under `build/reports/smsn/inspectMod/<modId>/`. Network calls, URL literals and thread starts are hints. Use `-PtargetClass=dev.shadowsoffire.placebo.patreon.WingsManager -Pmethod=init` to select methods explicitly. Drafts return at `HEAD` unconditionally: review initialization, side, conditions and return values before copying to `src/main/rules`.
- `validateRules` checks the schema, merged variants, config fields, predicates, version ranges and declared return types across all builds. Use `-Pplatform=1.20.1-forge` to limit the check to one Stonecutter project.
- `verifyRules` defaults to the active Stonecutter project and `-Pside=CLIENT` (or use `SERVER`). It applies eligible patches together in memory, then checks the serialized classes and data flow with ASM. A missing required patch, ambiguity, unsafe rewrite, invalid bytecode or no matches at all fails the task. This does not check external class linkage or run Minecraft.

For both checks, `-PrulesDir=build/reports/smsn/inspectMod/placebo` selects a separate directory of rule files without changing the packaged rules. For JARs without unambiguous metadata, pass `-PmodId=placebo` and, if needed, `-PmodVersion=8.6.0`.

Use separate patch IDs for operations that can both run. Use `variants` under one ID for alternative implementations, as in [FancyToasts](src/main/rules/fancytoasts.json). If only the class name changes, list `targets` instead. Matching is per class: two matching methods or variants in the same class are ambiguous, but two different classes can both be patched.

All builds package the same rules. `-Pplatform` selects the verifier's runtime, not a subset of patches. Use `match.desc`, `match.contains` and `match.absent` rather than `minecraft`, `minMinecraft` or `loaders`. Use `classMatch.fields` and `classMatch.methods` to require additional declared members by `name`, optionally `desc` and `static`. All listed members must be present. See [Aquamirae](src/main/rules/aquamirae.json) for synchronous and asynchronous cache paths.

- Set `optional: true` on a patch only when the feature itself can be absent. A missing class or method name is allowed; an existing method with an incompatible signature or failed structural check is not.
- Use `modAliases` on a rule for alternate IDs of the same mod. Only one ID registers the patch, and `disabledPatches` uses the canonical `modId`.
- `side: "CLIENT"` excludes dedicated servers. Reserve `versionRange` for mod behavior that cannot be distinguished structurally. Use one interval such as `[1.0,2.0)` or `(,2.0)` with the loader's version ordering.

A rule can share `target` or `targets`, `classMatch`, `match`, `when`, `at` and `action` in `defaults`. Patches override these defaults, then variants override the patch. Only `match` merges by key; other fields replace the inherited value, including `target` replacing `targets` and vice versa. See [Placebo](src/main/rules/placebo.json) for a shared method selector with different injection points.

For methods that cache their result, set `storeField` on `RETURN_VALUE` to assign and return the same reference, as in [Exposure](src/main/rules/exposure.json). This requires `HEAD` on an instance method. The target class must declare a non-static, non-final field whose descriptor exactly matches the method's reference return type. Use `verifyRules` with the target JAR to check the field.

## Why This Mod Exists?

Because in certain regions with strict network censorship, accessing specific websites is impossible. For example, in
China, websites like Patreon and GitHub are blocked and cannot be accessed normally. However, some popular mods, such as
Quark, have included code that requests these websites, and when these requests fail, it can cause the game to stutter
or crash. These issues typically occur during server startup or when players join. This mod was created to solve this
problem by blocking such network requests, improving game stability for players in affected regions.

- [关于夸克模组一直尝试连接至Patreon的问题](https://www.bilibili.com/video/BV14E421u7Kt/)
- [解决Quark模组无法加载赞助者信息无限报错的问题](https://www.bilibili.com/read/cv13814407/)
- [Quark#3160](https://github.com/VazkiiMods/Quark/issues/3160)
- [Quark#3331](https://github.com/VazkiiMods/Quark/issues/3331)
- [Quark#3416](https://github.com/VazkiiMods/Quark/issues/3416)

A few months ago, I noticed that my Minecraft server was taking nearly 10 minutes to start each time. After
investigating, I discovered that Quark was causing this issue. Upon searching the issue tracker, I found that the author
of Quark refused to address this problem, which led me to develop this mod to resolve it.

## Modrinth?

Modrinth doesn't like this mod ¯\\\_(ツ)\_/¯

I don't think this mod violates the [Modrinth's Content Rules](https://modrinth.com/legal/rules).

![screenshot-modrinth.png](./assets/screenshot-modrinth.png)

## Features

For Forge/NeoForge: Set `versionCheck = false` in `config/fml.toml` to disable the loader's update checker.  
For Fabric with ModMenu: Set `"update_checker": false` in `config/modmenu.json` to disable ModMenu's update checks.

**Forge**

- [Quark](https://www.curseforge.com/minecraft/mc-mods/quark "4.0-462") `夸克` Disables contributor list fetching on
  startup and player join. fewer celebrations;
- [Zeta](https://www.curseforge.com/minecraft/mc-mods/zeta "1.0-31") Block spam logs;
- [Nitrogen](https://github.com/The-Aether-Team/Nitrogen "1.20.1-1.0.11-neoforge") `氮` Disables supporters content for
  The Aether Team mods (e.g., disables MOA skins in The Aether);
- [Citadel](https://www.curseforge.com/minecraft/mc-mods/citadel "2.5.4") Use local assets instead of remote assets –
  prevents April Fools' crashes;
- [Alex's Caves](https://www.curseforge.com/minecraft/mc-mods/alexs-caves "1.1.4") Use local assets instead of remote
  assets;
- [Ad Astra](https://www.curseforge.com/minecraft/mc-mods/ad-astra "1.15.18") Blocks stations requests;
- [Bagus Lib](https://www.curseforge.com/minecraft/mc-mods/bagus-lib "1.20.1-5.3.0") Blocks supporters info requests;
- [Blueprint](https://www.curseforge.com/minecraft/mc-mods/blueprint "1.20.1-7.1.0") Respects
  `slabfishSettings.enabled=false` to block unnecessary requests;
- [Botania](https://www.curseforge.com/minecraft/mc-mods/botania "1.20.1-446-FORGE") `植物魔法` Disables contributor
  list fetches;
- [Enigmatic Legacy](https://www.curseforge.com/minecraft/mc-mods/enigmatic-legacy "2.29.0") `神秘遗物` Blocks update
  checks and "DevotedBelievers" fetches;
- [Exposure](https://www.curseforge.com/minecraft/mc-mods/exposure "1.7.15") Blocks golden camera skin requests;
- [M.R.U](https://www.curseforge.com/minecraft/mc-mods/mru "1.0.0+1.20.1-forge") Blocks API requests;
- [Immersive Engineering](https://www.curseforge.com/minecraft/mc-mods/immersive-engineering "2.29.0") Blocks special
  revolver skin requests;
- [Immersive Caves](https://www.curseforge.com/minecraft/mc-mods/immersive-caves "1.4.1") Blocks special revolver skin
  requests;
- [Inventory Profiles Next](https://www.curseforge.com/minecraft/mc-mods/inventory-profiles-next "forge-1.20.1-1.10.11")
  `一键背包整理Next` Disables update checks and telemetry requests;
- [Obscure API](https://www.curseforge.com/minecraft/mc-mods/obscure-api "15") Blocks mod list requests;
- [Petrolpark Library](https://www.curseforge.com/minecraft/mc-mods/petrolpark-library "1.20.1-1.0.6") Blocks badge
  fetch requests;
- [Placebo](https://www.curseforge.com/minecraft/mc-mods/placebo "1.20.1-8.6.0") Blocks patron trail requests and patron
  wing requests;
- [Ribbits](https://www.curseforge.com/minecraft/mc-mods/ribbits "3.0.2") Blocks patron hat requests and No more Pride Month;
- [Supplementaries](https://www.curseforge.com/minecraft/mc-mods/supplementaries "1.20-3.1.10") `锦致装饰` Prevents
  supporters info requests;
- [Titanium](https://www.curseforge.com/minecraft/mc-mods/titanium "1.20.1-3.8.23") `钛` Blocks reward requests;
- [Xaero's Minimap](https://www.curseforge.com/minecraft/mc-mods/xaeros-minimap "24.2.0_Forge_1.20") `Xaero的小地图`
  Disables update checks & patreon checks fetches;
- [Xaero's World Map](https://www.curseforge.com/minecraft/mc-mods/xaeros-world-map "1.38.8_Forge_1.20") `Xaero的世界地图`
  Disables update checks & patreon checks fetches;
- [ProjectE](https://www.curseforge.com/minecraft/mc-mods/projecte "1.0.1") `等价交换重制版` Blocks UUID check request;
- [Hexerei](https://www.curseforge.com/minecraft/mc-mods/hexerei "0.4.2.1") `魔法巫师` Blocks supporter requests;
- [Voidscape](https://www.curseforge.com/minecraft/mc-mods/voidscape "1.5.348") `虚空工艺` Blocks donator requests;
- [Additional Structures](https://modrinth.com/mod/additional-structures "4.1.2") `失落废墟` Blocks supporter requests;
- [TenshiLib](https://www.curseforge.com/minecraft/mc-mods/tenshilib "1.7.2") Blocks patreon requests;
- [Create Tram Additions](https://github.com/neebooo/Create-Tram-Additions "1.6") Blocks TTS requests;
- [Ars Nouveau](https://www.curseforge.com/minecraft/mc-mods/ars-nouveau "4.9.0") `新生魔艺` Blocks reward requests;
- [Immersive Portals](https://www.curseforge.com/minecraft/mc-mods/immersive-portals-for-forge "3.0.7") `沉浸式传送门`
  Blocks mod info requests;
- [Majrusz Library](https://www.curseforge.com/minecraft/mc-mods/majrusz-library "7.0.8") Blocks version check;
- [Kiwi Library](https://modrinth.com/mod/kiwi "11.8.29") Blocks reward requests;
- [Create: Steam 'n' Rails](https://www.curseforge.com/minecraft/mc-mods/create-steam-n-rails "1.5.1") `机械动力：汽鸣铁道` Blocks DevCaps requests;
- [All The Compatibility](https://modrinth.com/mod/all-the-compatibility "2.3.1") Blocks supporter requests;
- [UnionLib](https://www.curseforge.com/minecraft/mc-mods/unionlib "1.20.1-12.0.18-Forge") Disables cosmetics feature
  and blocks supporter requests;
- [Illager Revolution](https://www.curseforge.com/minecraft/mc-mods/illager-revolution "1.2") Blocks patreon requests;
- [FancyToasts](https://www.curseforge.com/minecraft/mc-mods/fancy-toasts) Blocks online credits requests and keeps local fallback credits;

**Fabric**

- [Nitrogen](https://github.com/The-Aether-Team/Nitrogen "1.20.1-1.0.15-fabric") `氮` Disables supporters content for
  The Aether Team mods (e.g., disables MOA skins in The Aether);
- [Ad Astra](https://www.curseforge.com/minecraft/mc-mods/ad-astra "1.15.18") Blocks stations requests;
- [Botania](https://www.curseforge.com/minecraft/mc-mods/botania "1.20.1-446-FABRIC") `植物魔法` Disables contributor
  list fetches;
- [Exposure](https://www.curseforge.com/minecraft/mc-mods/exposure "1.7.15") Blocks golden camera skin requests;
- [M.R.U](https://www.curseforge.com/minecraft/mc-mods/mru "1.0.0+1.20.1-fabric") Blocks API requests;
- [Inventory Profiles Next](https://www.curseforge.com/minecraft/mc-mods/inventory-profiles-next "fabric-1.20.1-1.10.11")
  `一键背包整理Next` Disables update checks and telemetry requests;
- [Iris Shaders](https://www.curseforge.com/minecraft/mc-mods/irisshaders "1.6.4+1.20") Blocks update requests;
- [Ribbits](https://www.curseforge.com/minecraft/mc-mods/ribbits "3.0.2") Blocks patron hat requests and No more Pride Month;
- [Supplementaries](https://www.curseforge.com/minecraft/mc-mods/supplementaries "1.20-3.1.10") `锦致装饰` Prevents
  supporters info requests;
- [Xaero's Minimap](https://www.curseforge.com/minecraft/mc-mods/xaeros-minimap "24.2.0_Fabric_1.20") `Xaero的小地图`
  Disables update checks & patreon checks fetches;
- [Xaero's World Map](https://www.curseforge.com/minecraft/mc-mods/xaeros-world-map "1.38.8_Fabric_1.20") `Xaero的世界地图`
  Disables update checks & patreon checks fetches;
- [TenshiLib](https://www.curseforge.com/minecraft/mc-mods/tenshilib-fabric "1.7.6") Blocks patreon requests;
- [Create Tram Additions](https://github.com/neebooo/Create-Tram-Additions "1.6") Blocks TTS requests;
- [Immersive Portals](https://www.curseforge.com/minecraft/mc-mods/immersive-portals-mod "3.0.7") `沉浸式传送门` Blocks
  mod info requests;
- [Majrusz Library](https://www.curseforge.com/minecraft/mc-mods/majrusz-library "7.0.8") Blocks version check;
- [Kiwi Library](https://modrinth.com/mod/kiwi "11.8.29") Blocks reward requests;
- [Create: Steam 'n' Rails](https://www.curseforge.com/minecraft/mc-mods/create-steam-n-rails "1.5.1") `机械动力：汽鸣铁道` Blocks DevCaps requests;
- [UnionLib](https://www.curseforge.com/minecraft/mc-mods/unionlib "1.20.1-12.0.18-Fabric") Disables cosmetics feature
  and blocks supporter requests;
- [FancyToasts](https://www.curseforge.com/minecraft/mc-mods/fancy-toasts) Blocks online credits requests and keeps local fallback credits;

## F.A.Q

1. Will XX Minecraft version be supported?  
   The author can only guarantee maintenance for current mainstream versions and versions the author actively plays.
2. Can I include `Save My Shaky Network` in a modpack?  
   ✅ Yes! It's recommended to
   use [Modrinth .mrpack](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack) or CurseForge
   modpack ZIP format.  
   ❌ Do not directly include the mod binary (`.jar`) in your modpack—prioritize user security.
3. Add support for [I18nUpdateMod](https://github.com/CFPAOrg/I18nUpdateMod3)?  
   Never, I can't get a mod that needs a network to work after losing it. Maybe God can. 😇

## License

This mod is distributed under [MIT license](https://github.com/gizmo-ds/smsn-mod/blob/1.20.1/LICENSE)