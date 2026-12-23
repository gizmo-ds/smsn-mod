# Contributing

**English** | [简体中文](CONTRIBUTING.zh-CN.md) · [README](README.md) · [Building](docs/building.md) · [Patch Rules](docs/patch-rules.md)

## Scope

Contributions welcome: new mod patch rules, fixes for updated mods, translations, and bug reports.

- **In scope:** Blocking non-essential network requests (update checks, supporter/Patreon lists, telemetry, cosmetics, etc.) without breaking core mod features.
- **Rules first:** Prefer YAML rules (`src/main/rules/*.yaml`) over Mixins. Only add Mixins when a patch cannot be expressed as a rule.
- **No mod JARs:** Never commit third-party mod JARs to the repository.

## Adding or Updating a Mod

1. **Pick the mod JAR(s)** — Prefer the most-downloaded CurseForge release for the target Minecraft version. If the mod is not published on CurseForge, use Modrinth.
2. **Draft and write the rule** — Run `inspectMod`, refine `src/main/rules/<modId>.yaml`, and record analyzed JARs in `sources`. See [Patch Rules](docs/patch-rules.md) for syntax, options, and actions.
3. **Update config & language files** — Add config entries if needed and update `src/main/resources/assets/smsn/lang/` (`en_us.json`, `zh_cn.json`). For Simplified Chinese mod names (`smsn.mod.<id>` in `zh_cn.json`), use [HMCL `mod.csv`](https://raw.githubusercontent.com/HMCL-dev/HMCL/main/HMCL/src/main/resources/assets/addon/mod.csv).
4. **Update the supported mod catalog** — Add project links and bilingual descriptions to [docs/mods.yaml](docs/mods.yaml) under the canonical mod ID (do not list aliases separately), then run `generateModDocs`.

## Checks Before Opening a PR

Run from the repository root:

```sh
./gradlew validateRules
./gradlew verifyRules -Pplatform=1.20.1-forge -PmodJar=/path/to/Mod.jar
./gradlew generateModDocs validateModDocs
```

If you also change Java code or build configuration, run tests and verify the build (see [Building](docs/building.md)):

```sh
./gradlew test
```

## Translations

Edit or add locale files under `src/main/resources/assets/smsn/lang/` using `en_us.json` as the reference.

## AI-Assisted Contributions

- AI-assisted contributions are welcome.
- You must fully understand and review any AI-generated code before submitting it—you are responsible for everything in your PR.
- **No AI `Co-Authored-By` trailers:** Commits attributing AI tools or vendors in `Co-Authored-By` are not allowed (no free advertising for AI vendors).

## Issues & PRs

- **Issues / mod requests:** Include the mod link (CurseForge/Modrinth), exact mod version, Minecraft version and loader, and logs/crash reports (preferably via [mclo.gs](https://mclo.gs/)).
- **Major or breaking changes:** Open an issue and discuss thoroughly before submitting a PR.
- **Commits:** Prefer [Conventional Commits](https://www.conventionalcommits.org/).
- **PR description:** Note which mod versions and loaders you verified (with `verifyRules` or in-game).
