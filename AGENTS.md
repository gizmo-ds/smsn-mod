# SMSN contributor notes

## Build and test

- Run Gradle from the root with **JDK 25**. Foojay supplies target JDKs 17, 21 and 25.
- Fabric spans all targets. Forge stops at 1.20.1 and NeoForge starts at 1.21.1. Check the [compatibility table](docs/building.md#targets) for exact version ranges.
- Stonecutter shares `src/` across targets. Preserve conditional comments and inactive branches. Edit dependencies in `stonecutter.properties.yaml` and check `settings.gradle.kts` for exact target names.
- Build another target directly with `./gradlew :1.20.1-forge:build` without changing `versions/current`.
- Run `./gradlew validateRules validateModDocs test` across targets. Use `./gradlew buildAndCollect` to package all builds.

## Patch rules

- Block only nonessential requests. Preserve initialization, local state and cleanup. Prefer [YAML rules](docs/patch-rules.md) in `src/main/rules/` and use handwritten Mixins only when rules cannot express the change.
- All builds ship the same rules. Runtime matching uses bytecode structure. Record analyzed JARs in `sources` for provenance and narrow matches with descriptors and call sites. Never commit third-party JARs.
- Keep `modId:patch_id` stable because users save it in `disabledPatches`. Use `variants` for alternatives and separate IDs for patches that must run together.
- `./gradlew inspectMod -PmodJar=/path/to/Mod.jar` drafts unconditional returns. Review what each return would skip before using it.
- Run `./gradlew verifyRules -Pplatform=1.20.1-forge -PmodJar=/path/to/Mod.jar` against the actual mod. Omitting `-Pplatform` selects the active target. The default side is `CLIENT`. Repeat with `-Pside=SERVER` for shared patches.
- `validateRules` checks definitions. `verifyRules` checks rewritten bytecode in memory and accepts unknown hashes unless `-PstrictSource=true` is set. Report in-game tests separately, including mod versions, loaders and sides.

## Contributions

- For new mods, update `en_us.json` and `zh_cn.json` under `src/main/resources/assets/smsn/lang/`. Edit `docs/mods.yaml` under the canonical ID, then run `./gradlew generateModDocs validateModDocs` to refresh both catalogs.
- Keep user-visible changes since the last release in the `Unreleased` sections of both changelogs. Leave `mod.version` unchanged until release preparation.
- Follow [Contributing](CONTRIBUTING.md). Prefer Conventional Commits and omit AI `Co-Authored-By` trailers.
