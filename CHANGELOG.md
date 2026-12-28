# Changelog

**English** | [简体中文](CHANGELOG.zh-CN.md)

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Starting with 2.0.0, this project follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Combines 1.20.1 (Fabric/Forge) and 1.21.1 (Fabric/NeoForge) releases from 1.2.7 onward. Dual-branch version links point to 1.20.1 (see also [1.21.1 commits](https://github.com/gizmo-ds/smsn-mod/commits/1.21.1/)).

## [Unreleased]

## [2.1.0] - 2026-12-28

### Added

- Added an option to block Epic Fight online cosmetics and automatic login requests, allowed by default ([#23](https://github.com/gizmo-ds/smsn-mod/issues/23)).
- HammerLib startup repost checks, online updates to the built-in URL list, and online emissive skin lookups are blocked by default ([#24](https://github.com/gizmo-ds/smsn-mod/issues/24)).

### Changed

- Existing `smsn.json` files missing newly added options are automatically backed up to `smsn.json.bak` and updated with default values on startup.
- The UnionLib cosmetics cache patch now uses `unionlib:obtain_all_cosmetics` in `disabledPatches`, preserving existing exclusions.

## [2.0.1] - 2026-12-27

### Fixed

- Fixed unresponsive buttons on SMSN warning screens, including the missing Cloth Config prompt ([#22](https://github.com/gizmo-ds/smsn-mod/issues/22)).

## [2.0.0] - 2026-12-26

### Added

- Added a YAML-based patch rule system that matches bytecode patterns to improve compatibility across mod versions.
- Support for Minecraft 1.21.11, 26.1–26.1.2, 26.2, 26.3, and 26.4 on Fabric and NeoForge.
- KubeJS startup update checks are blocked by default.
- Mortaar (bundled with Chalk 2.0.x) supporter checks are blocked by default ([#21](https://github.com/gizmo-ds/smsn-mod/issues/21)).
- Expand **Unloaded Mods** to configure mods before installing them.
- Search settings by mod ID.
- Search **Advanced · Patches** by patch ID, mod name, or mod ID.
- When `disabledMixins` contains entries that need manual migration, SMSN logs a warning and shows a warning screen at startup.
- **Advanced · Patches** distinguishes patches applied in the current session from those enabled for the next launch.
- **Advanced · Patches** marks handwritten Mixins with a gold `[Mixin]` label.
- **Advanced · Patches** shows unavailable optional patches as **Not applicable** and excludes them from the applied count.

### Changed

- Renamed **General** to **Network Requests** and **QoL** to **Quality of Life**.
- **Breaking change** — `disabledPatches` replaces `disabledMixins`, so disable the corresponding patches again under **Advanced · Patches** before saving and restart the game.
- Migrated to Stonecutter so all supported Minecraft versions and mod loaders share one codebase.
- Fabric builds for 1.20.1 and 1.21.1 now require Minecraft 1.20.1 and 1.21–1.21.1 respectively.
- Raised the minimum Cloth Config version for the settings screen to 6.3.81 (1.18.2), 8.1.77 (1.19.2), and 15.0.130 (Fabric 1.21.1).
- Minecraft 1.20.1: Renamed `vazkiiModsSpamLogs` to `zetaSpamLogs` without changing your saved preference.
- Forge 1.19.2: The Additional Structures supporter check setting migrates to `XxRexRaptorxXModsSupporterCheck` without changing which requests are blocked.
- Tram Additions: If text-to-speech was disabled at startup, restart after enabling it to reconnect.
- FancyToasts: Always use local credits without network requests.
- Aquamirae: Fall back to cached keepsake data when online checks are disabled.
- Fabric: Improved blocking of Inventory Profiles Next update checks and user tracking, including manual update checks.

### Fixed

- Nitrogen patch not applying when registered as `nitrogen_internals`.
- Voidscape: Keep donor lookups safe when online checks are blocked.
- Tram Additions no longer sends announcement text to the speech service when text-to-speech is disabled.
- Disabling text-to-speech in Tram Additions no longer interrupts train processing.
- Tram Additions now saves its data on shutdown even if the text-to-speech setting changed during play.
- Exposure can refresh its supporter list after online checks were blocked.
- Invalid Quark celebration settings now fall back to the default.
- Unreadable configuration files are preserved when the game starts with default settings.

## [1.4.5] - 2026-09-12

### Fixed

- NeoForge: Crash checking keepsakes in [Aquamirae](https://www.curseforge.com/minecraft/mc-mods/aquamirae) > 7.2.6 ([#20](https://github.com/gizmo-ds/smsn-mod/issues/20)).

## [1.4.4] - 2026-09-12

### Added

- NeoForge: Option to disable [Aquamirae](https://www.curseforge.com/minecraft/mc-mods/aquamirae) keepsake checks.

## [1.4.3] - 2026-07-09

### Added

- Forge/NeoForge: Block [Iron's Lib](https://www.curseforge.com/minecraft/mc-mods/irons-lib) Patreon checks.

## [1.4.2] - 2026-06-11

### Added

- Forge: Block [ManaitaPlusGeneral](https://www.curseforge.com/minecraft/mc-mods/manaita-plus-general) update checks.

## [1.4.1] - 2026-04-30

### Added

- Mod version checks in `MixinConfigPlugin`.

### Fixed

- Mixin conflict crash with Fancy Toasts 1.4.7 ([#16](https://github.com/gizmo-ds/smsn-mod/issues/16)).

## [1.4.0] - 2026-04-12

### Added

- Fabric/Forge/NeoForge: [Fancy Toasts](https://www.curseforge.com/minecraft/mc-mods/fancy-toasts) requests credits only when opening the credits screen.
- NeoForge: Local assets fallback for [Alex's Caves (Unofficial Port)](https://www.curseforge.com/minecraft/mc-mods/alexs-caves-unofficial-port).
- NeoForge: Block [Voidscape](https://www.curseforge.com/minecraft/mc-mods/voidscape) donor requests.

## [1.3.9] - 2026-03-03

### Added

- NeoForge: Local assets fallback for [Citadel](https://www.curseforge.com/minecraft/mc-mods/citadel).

## [1.3.8] - 2026-02-24

### Added

- Forge: Block [Illager Revolution](https://www.curseforge.com/minecraft/mc-mods/illager-revolution) Patreon requests.

## [1.3.7] - 2026-02-14

### Added

- Fabric/Forge/NeoForge: Disable [UnionLib](https://www.curseforge.com/minecraft/mc-mods/unionlib) cosmetics and block supporter requests.
- Forge/NeoForge: Block [All The Compatibility](https://modrinth.com/mod/all-the-compatibility) supporter requests ([#15](https://github.com/gizmo-ds/smsn-mod/issues/15)).
- 1.21.1 (Fabric): Support for [Additional Structures](https://modrinth.com/mod/additional-structures).
- 1.21.1 (Fabric/NeoForge): Option to hide StopModReposts messages.

## [1.3.6] - 2025-12-31

### Added

- 1.20.1 (Fabric/Forge): Block [Create: Steam 'n' Rails](https://www.curseforge.com/minecraft/mc-mods/create-steam-n-rails) developer cape requests.
- Forge/NeoForge: Warning screen when FML version checker is enabled.
- Fabric: Warning screen when Mod Menu update checker is enabled.

## [1.3.5] - 2025-12-06

### Added

- Forge/NeoForge: Option to suppress repetitive [Zeta](https://www.curseforge.com/minecraft/mc-mods/zeta) log messages.
- Fabric/Forge/NeoForge: Option to disable [Ribbits](https://www.curseforge.com/minecraft/mc-mods/ribbits) Pride Month effects.

## [1.3.4] - 2025-11-18

### Added

- Fabric/Forge/NeoForge: Block [Kiwi Library](https://modrinth.com/mod/kiwi) reward requests.
- 1.20.1 (Fabric/Forge): Block [Majrusz Library](https://www.curseforge.com/minecraft/mc-mods/majrusz-library) version checks.

## [1.3.3] - 2025-11-08

### Added

- NeoForge: Block [Quark](https://www.curseforge.com/minecraft/mc-mods/quark) contributor list requests.
- 1.21.1 (Fabric/NeoForge): Missing mod name translations.

## [1.3.2] - 2025-10-29

### Added

- Forge/NeoForge: Block [Ars Nouveau](https://www.curseforge.com/minecraft/mc-mods/ars-nouveau) reward requests.
- Block Immersive Portals mod info requests ([Fabric](https://www.curseforge.com/minecraft/mc-mods/immersive-portals-mod), [Forge/NeoForge](https://www.curseforge.com/minecraft/mc-mods/immersive-portals-for-forge)).
- 1.21.1 (Fabric/NeoForge): Mixins category in the config screen.

### Changed

- 1.21.1 (Fabric/NeoForge): Refactored config API.

## [1.3.1] - 2025-09-25

### Fixed

- Fabric/Forge: Renamed Create Tram Additions option from `createTramAdditionsTTL` to `createTramAdditionsTTS`.

## [1.3.0] - 2025-09-25

### Added

- Fabric/Forge: Option to disable individual mixins.
- Fabric/Forge: Block [Create Tram Additions](https://github.com/neebooo/Create-Tram-Additions) TTS requests.

### Removed

- Forge: [Blue Archives Craft](https://www.mcmod.cn/class/20585.html) support (no public download).

## [1.2.10] - 2025-09-02

### Added

- Fabric/Forge/NeoForge: Block [TenshiLib](https://github.com/Flemmli97/TenshiLib) Patreon requests.
- Forge/NeoForge: Block [Additional Structures](https://modrinth.com/mod/additional-structures) supporter requests.

## [1.2.9] - 2025-08-31

### Added

- Forge/NeoForge: Block [Hexerei](https://www.curseforge.com/minecraft/mc-mods/hexerei) supporter requests.
- Forge: Block [Voidscape](https://www.curseforge.com/minecraft/mc-mods/voidscape) donor requests.

## [1.2.8-hotfix1] - 2025-08-23

### Fixed

- Forge: Missing English and Simplified Chinese labels for Blue Archives Craft update check.

## [1.2.8] - 2025-08-23

### Added

- 1.20.1 (Fabric/Forge): Ukrainian translation ([#11](https://github.com/gizmo-ds/smsn-mod/pull/11)).
- Forge: Block [Blue Archives Craft](https://www.mcmod.cn/class/20585.html) update checks.
- Forge: Option to reduce Quark celebrations frequency.

## [1.2.7] - 2025-08-10

### Added

- Forge/NeoForge: Block [ProjectE](https://www.curseforge.com/minecraft/mc-mods/projecte) UUID checks.
- Forge: Block [Botania](https://www.curseforge.com/minecraft/mc-mods/botania) contributor list requests.
- 1.20.1 (Fabric): Block [Nitrogen](https://github.com/The-Aether-Team/Nitrogen) supporter requests.

### Changed

- Refactored config API (Fabric/Forge/NeoForge).
- 1.21.1 (Fabric/NeoForge): Updated missing Cloth Config screen.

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
