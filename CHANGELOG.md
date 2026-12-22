# Changelog

All notable changes to Save My Shaky Network are documented here.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).
Version numbers do not guarantee [Semantic Versioning](https://semver.org/spec/v2.0.0.html) compatibility.

This history combines the Minecraft 1.20.1 (Fabric and Forge) and 1.21.1 (Fabric and NeoForge) releases
from 1.2.7 onward. Dates are from the release build commits. For versions released on both branches,
the heading links to the 1.20.1 changes; see also the [1.21.1 history](https://github.com/gizmo-ds/smsn-mod/commits/1.21.1/).

## [Unreleased]

### Added

- Experimental Fabric and NeoForge builds for Minecraft 1.21.11, 26.1.2, and 26.2.

### Changed

- All Minecraft versions and loaders now build from one source tree using Stonecutter.
  Run `./gradlew buildAndCollect` to collect the jars for all targets.
- All builds share the same patch rules. Compatibility depends on the installed mod's classes and methods rather than a Minecraft version or loader list. Some integrations still require loader-specific Mixins.
- Configuration screens show options for installed mods. Quark and Zeta share one logging switch.
- FancyToasts uses local credits instead of requesting online credits when the screen opens. Aquamirae can use its local cache when online checks are disabled.
- Inventory Profiles Next no longer starts its update and tracking timers when disabled. This also blocks manual checks.
- The Patches tab now lets you disable individual patches by `modId:patch_id`.
  Disabled entries are stored in `disabledPatches`. Old `disabledMixins` entries are ignored.

### Fixed

- Disabled integrations and mod version limits are now respected when loading dynamic Mixins.
- The Nitrogen patch now detects `nitrogen_internals`. FancyToasts uses one credits toggle across versions.
  Existing disabled patch entries carry over to the new IDs.

## [1.4.5] - 2026-09-12

### Fixed

- NeoForge: Fixed a crash when checking keepsakes in [Aquamirae](https://www.curseforge.com/minecraft/mc-mods/aquamirae)
  versions newer than 7.2.6 ([#20](https://github.com/gizmo-ds/smsn-mod/issues/20)).

## [1.4.4] - 2026-09-12

### Added

- NeoForge: Added an option to disable [Aquamirae](https://www.curseforge.com/minecraft/mc-mods/aquamirae) keepsake checks.

## [1.4.3] - 2026-07-09

### Added

- Forge and NeoForge: Added an option to block [Iron's Lib](https://www.curseforge.com/minecraft/mc-mods/irons-lib) Patreon checks.

## [1.4.2] - 2026-06-11

### Added

- Forge: Added an option to block [ManaitaPlusGeneral](https://www.curseforge.com/minecraft/mc-mods/manaita-plus-general) update checks.

## [1.4.1] - 2026-04-30

### Added

- `MixinConfigPlugin` can now check a mod's version before applying a mixin.

### Fixed

- Fixed a crash caused by a mixin conflict with Fancy Toasts 1.4.7 ([#16](https://github.com/gizmo-ds/smsn-mod/issues/16)).

## [1.4.0] - 2026-04-12

### Added

- Fabric, Forge, and NeoForge: [Fancy Toasts | Better Advancements](https://www.curseforge.com/minecraft/mc-mods/fancy-toasts)
  now requests credits only when the credits screen opens.
- NeoForge: [Alex's Caves (Unofficial Port)](https://www.curseforge.com/minecraft/mc-mods/alexs-caves-unofficial-port)
  can now use local assets instead of downloading them.
- NeoForge: Added support for blocking [Voidscape](https://www.curseforge.com/minecraft/mc-mods/voidscape) donor requests.

## [1.3.9] - 2026-03-03

### Added

- NeoForge: [Citadel](https://www.curseforge.com/minecraft/mc-mods/citadel) can now use local assets instead of downloading them.

## [1.3.8] - 2026-02-24

### Added

- Forge: Added support for blocking [Illager Revolution](https://www.curseforge.com/minecraft/mc-mods/illager-revolution) Patreon requests.

## [1.3.7] - 2026-02-14

### Added

- Fabric, Forge, and NeoForge: Added support for disabling [UnionLib](https://www.curseforge.com/minecraft/mc-mods/unionlib)
  cosmetics and blocking supporter requests.
- Forge and NeoForge: Added support for blocking [All The Compatibility](https://modrinth.com/mod/all-the-compatibility)
  supporter requests ([#15](https://github.com/gizmo-ds/smsn-mod/issues/15)).
- Fabric on Minecraft 1.21.1: Added support for [Additional Structures](https://modrinth.com/mod/additional-structures).
- Fabric and NeoForge on Minecraft 1.21.1: Added an option to hide StopModReposts messages.

## [1.3.6] - 2025-12-31

### Added

- Fabric and Forge on Minecraft 1.20.1: Added support for blocking developer cape requests from
  [Create: Steam 'n' Rails](https://www.curseforge.com/minecraft/mc-mods/create-steam-n-rails).
- Forge and NeoForge: Added a warning screen when the FML version checker is enabled.
- Fabric: Added a warning screen when the Mod Menu update checker is enabled.

## [1.3.5] - 2025-12-06

### Added

- Forge and NeoForge: Added an option to suppress repetitive [Zeta](https://www.curseforge.com/minecraft/mc-mods/zeta) log messages.
- Fabric, Forge, and NeoForge: Added an option to disable Pride Month effects in [Ribbits](https://www.curseforge.com/minecraft/mc-mods/ribbits).

## [1.3.4] - 2025-11-18

### Added

- Fabric, Forge, and NeoForge: Added support for blocking [Kiwi Library](https://modrinth.com/mod/kiwi) reward requests.
- Fabric and Forge on Minecraft 1.20.1: Added support for blocking [Majrusz Library](https://www.curseforge.com/minecraft/mc-mods/majrusz-library) version checks.

## [1.3.3] - 2025-11-08

### Added

- NeoForge: Added support for blocking [Quark](https://www.curseforge.com/minecraft/mc-mods/quark) contributor list requests.
- Fabric and NeoForge on Minecraft 1.21.1: Added missing translations for mod names.

## [1.3.2] - 2025-10-29

### Added

- Forge and NeoForge: Added support for blocking [Ars Nouveau](https://www.curseforge.com/minecraft/mc-mods/ars-nouveau) reward requests.
- Added support for blocking Immersive Portals mod information requests on
  [Fabric](https://www.curseforge.com/minecraft/mc-mods/immersive-portals-mod) and
  [Forge and NeoForge](https://www.curseforge.com/minecraft/mc-mods/immersive-portals-for-forge).
- Fabric and NeoForge on Minecraft 1.21.1: Added a Mixins category to the configuration screen.

### Changed

- Fabric and NeoForge on Minecraft 1.21.1: Refactored the configuration API.

## [1.3.1] - 2025-09-25

### Fixed

- Fabric and Forge: Corrected the Create Tram Additions text-to-speech setting from `createTramAdditionsTTL`
  to `createTramAdditionsTTS` in the configuration and its labels.

## [1.3.0] - 2025-09-25

### Added

- Fabric and Forge: Added an option to disable individual mixins.
- Fabric and Forge: Added support for blocking [Create Tram Additions](https://github.com/neebooo/Create-Tram-Additions) text-to-speech requests.

### Removed

- Forge: Dropped support for [Blue Archives Craft](https://www.mcmod.cn/class/20585.html) because the mod had no public download.

## [1.2.10] - 2025-09-02

### Added

- Fabric, Forge, and NeoForge: Added support for blocking [TenshiLib](https://github.com/Flemmli97/TenshiLib) Patreon requests.
- Forge and NeoForge: Added support for blocking [Additional Structures](https://modrinth.com/mod/additional-structures) supporter requests.

## [1.2.9] - 2025-08-31

### Added

- Forge and NeoForge: Added support for blocking [Hexerei](https://www.curseforge.com/minecraft/mc-mods/hexerei) supporter requests.
- Forge: Added support for blocking [Voidscape](https://www.curseforge.com/minecraft/mc-mods/voidscape) donor requests.

## [1.2.8-hotfix1] - 2025-08-23

### Fixed

- Forge: Restored the missing English and Simplified Chinese labels for the Blue Archives Craft update check.

## [1.2.8] - 2025-08-23

### Added

- Fabric and Forge on Minecraft 1.20.1: Added a Ukrainian translation ([#11](https://github.com/gizmo-ds/smsn-mod/pull/11)).
- Forge: Added support for blocking [Blue Archives Craft](https://www.mcmod.cn/class/20585.html) update checks.
- Forge: Added an option to reduce the frequency of Quark celebrations.

## [1.2.7] - 2025-08-10

### Added

- Forge and NeoForge: Added support for blocking [ProjectE](https://www.curseforge.com/minecraft/mc-mods/projecte) UUID checks.
- Forge: Added support for blocking [Botania](https://www.curseforge.com/minecraft/mc-mods/botania) contributor list requests.
- Fabric on Minecraft 1.20.1: Added support for blocking [Nitrogen](https://github.com/The-Aether-Team/Nitrogen) supporter requests.

### Changed

- Refactored the configuration API on Fabric, Forge, and NeoForge.
- Fabric and NeoForge on Minecraft 1.21.1: Updated the screen shown when Cloth Config is missing.

[Unreleased]: https://github.com/gizmo-ds/smsn-mod/compare/918aaeed3b6038d2b753e6de3dc77675100c5952...HEAD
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
