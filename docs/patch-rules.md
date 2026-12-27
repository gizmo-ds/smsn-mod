# Patch Rules

**English** | [简体中文](patch-rules.zh-CN.md) · [Contributing](../CONTRIBUTING.md) · [README](../README.md)

All paths and commands below are relative to the repository root. For the end-to-end contribution checklist, mod JAR selection, and translation conventions, see [CONTRIBUTING.md](../CONTRIBUTING.md).

## Files & Schema

- One rule per YAML document in `src/main/rules/*.yaml`. All builds bundle the same rules into `META-INF/smsn/patches.json`.
- Quote JVM descriptors, versions, digests, and string constants. Anchors, aliases, merge keys, and explicit tags are not supported.
- Map [schema.json](../src/main/rules/schema.json) to `src/main/rules/*.yaml` in your IDE for completion and syntax checks.
- Disabled patches are saved in `disabledPatches` as `modId:patch_id` (or full class name for Mixins; hover a patch in-game to view its ID).

## Gradle Tasks

Input JARs are read as data only and never added to any classpath.

| Task | Purpose | Key options |
| --- | --- | --- |
| `inspectMod` | Scan one JAR and write `report.txt` + `<modId>.yaml` draft to `build/reports/smsn/inspectMod/<modId>/` | `-PmodJar=<jar>`, `-PtargetClass=<fqcn>`, `-Pmethod=<name>`, `-PmodId=<id>` |
| `validateRules` | Check rule structure, sources, merged variants, config fields, predicates, and return types in code, not via JSON Schema | `-Pplatform=<target>`, `-PrulesDir=<dir>` |
| `verifyRules` | Apply rules in memory to a JAR and use ASM to check bytecode and data flow only in rewritten classes | `-PmodJar=<jar>`, `-Pplatform=<target>`, `-Pside=CLIENT\|SERVER`, `-PrulesDir=<dir>`, `-PmodId=<id>`, `-PstrictSource=true` |
| `generateModDocs` | Regenerate [mods.md](mods.md) and [mods.zh-CN.md](mods.zh-CN.md) | — |
| `validateModDocs` | Check [mods.yaml](mods.yaml) and verify generated mod lists are up to date | — |

```sh
./gradlew inspectMod -PmodJar=/path/to/Mod.jar
./gradlew inspectMod -PmodJar=/path/to/Placebo.jar \
  -PtargetClass=dev.shadowsoffire.placebo.patreon.WingsManager -Pmethod=init
./gradlew validateRules
./gradlew verifyRules -Pplatform=1.20.1-forge -PmodJar=/path/to/Mod.jar
./gradlew generateModDocs validateModDocs
```

- **`inspectMod`** flags network calls (including `HttpRequest.get`/`head` wrappers), URL literals and thread starts as hints. It records version/filename/SHA-256 when the version is known. Drafts are unconditional, one per overload. It can infer `ARGUMENT` or `EMPTY_ENUM_SET` from a directly returned fallback, and `SKIP_STATIC_REFRESH` from a guarded refresh in `<clinit>`. Check `report.txt` for candidates without a safe inferred fallback. Review side, conditions and skipped code before copying a draft to `src/main/rules/`.
- **`verifyRules`** defaults to the active Stonecutter target and `-Pside=CLIENT`. It checks the input JAR's SHA-256 against `sources` (`MATCH` / `UNKNOWN`; pass `-PstrictSource=true` to fail on `UNKNOWN`). It reports the injection point and return preset, or the mismatched signature, class constraint or call site. It does not check external class linkage or launch Minecraft.
- Use `-PrulesDir=<dir>` to test drafts without changing `src/main/rules/`, and `-PmodId=<id>` when a JAR declares multiple mods.

## Source JARs

- Top-level `sources` records analyzed JARs (provenance only; stripped from `patches.json`). Keys match `[a-z][a-z0-9_-]*`; each entry has quoted `version`, 64-hex `sha256`, and optional `artifact` (filename without path).
- Patches and variants reference one ID or a unique non-empty array via `source` (variant replaces patch; disallowed in `defaults`; implicit when only one source exists). See [Placebo](../src/main/rules/placebo.yaml).
- `validateRules` rejects malformed entries or unknown IDs and warns on duplicate digests or unused sources.

## Supported Mods

- Maintain links and bilingual descriptions in [mods.yaml](mods.yaml) under the canonical mod ID (do not list aliases separately). Display names come from `smsn.mod.<id>` in the language files.
- The generated [catalog](mods.md) merges compiled rules and handwritten Mixins across all Stonecutter targets. Run `generateModDocs` after edits, and `validateModDocs` to check sync.

## Writing Rules

- **IDs, `targets`, and `variants`** — Use separate patch IDs when multiple patches should run together. Use `targets` when only the class name varies, and `variants` under one ID for mutually exclusive implementations (see [FancyToasts](../src/main/rules/fancytoasts.yaml)). Matching is per class: multiple matching methods or variants in the same class are ambiguous, while different classes can both be patched.
- **`defaults`** — Share `target`/`targets`, `classMatch`, `match`, `when`, `at`, and `action` across patches. Override order: `defaults` → patch → variant. Only `match` merges by key; all other fields replace (`target` and `targets` replace each other). See [Placebo](../src/main/rules/placebo.yaml).
- **Matching** — Narrow methods with `match.desc`, `match.contains`, and `match.absent`. Require declared class members with `classMatch.fields` and `classMatch.methods` (`name`, optional `desc` and `static`; all must exist). See [Aquamirae](../src/main/rules/aquamirae.yaml).
- **Multiple targets** — A method can move to another class while the original class still exists. At runtime, a target class without the expected method name is skipped without a warning (non-optional patches log it at `DEBUG`). Unless the patch is optional, `verifyRules` requires at least one target to match. A method with the expected name but an incompatible signature or structure still fails verification.
- **`optional: true`** — Use only when the feature itself may be absent. Missing classes or method names are allowed; incompatible signatures or failed structural checks still fail.
- **`modAliases`** — Alternate IDs for the same mod. Only one ID registers the patch; `disabledPatches` always uses the canonical `modId`.
- **`side`** — Use `side: "CLIENT"` to skip dedicated servers. Otherwise match by structure only; mod versions are never used to select patches.
- **Types after merging** — `RETURN_VALUE` requires `match.desc` or `match.returns` specifying a non-void return type. `when.testArgument` requires `HEAD` and a full `match.desc`; its zero-based index must select a `String` parameter.
- **`at.catch`** — For `INVOKE`, omit `catch` only for unprotected calls. If specified, at least one handler must cover the call and every covering handler must match the declared type exactly. Catch-all handlers and `java/lang/Throwable` are never allowed.
- **Error handling** — At runtime, incompatible or conflicting patches on the same method are skipped with a warning (other methods still apply). `verifyRules` fails on missing required patches, ambiguity, unsafe rewrites, invalid bytecode in rewritten classes, or zero matches.

## Actions

- **`SKIP_INVOKE`** — Skips a `void` call after evaluating receiver and arguments. Supports static, interface, and restricted `INVOKEVIRTUAL` calls (owner must be the target class, or target directly extends `java.lang.Object` and owner is not `java.lang.Object`, since external classes are not resolved to check `protected` access).
- **Constructors** — `match.method: "<init>"` requires an exact `(...)V` descriptor and `SKIP_INVOKE` on a normal method call. Skipping a superclass or other constructor invocation and returning early from a constructor are not supported.
- **`SKIP_STATIC_REFRESH`** — Only for static `<clinit>()V` with a fallback factory, one straight-line refresh in a `try`, a catch that prints the exception, and a single static assignment. Specify one `classMatch.fields` entry with `name`, `desc` and `static: true`. For this action `match.contains` must list the factory and every ordinary call in the `try` in order, including constructors. The guard branches around the refresh to the original assignment, preserving `final`. Extra writes, calls or control flow outside this pattern reject the patch. See [HammerLib](../src/main/rules/hammerlib.yaml).
- **`ARGUMENT`** — `value: { preset: ARGUMENT, index: 0 }` returns the first parameter. The zero-based index excludes `this` and counts a `long` or `double` as one parameter. Its descriptor must equal the return descriptor.
- **`EMPTY_ENUM_SET`** — `value: { preset: EMPTY_ENUM_SET, enumType: example/Outer$Flag }` returns a fresh `EnumSet` when the original method already calls `EnumSet.noneOf` with that class literal. Both this preset and `ARGUMENT` require a top-level `RETURN_VALUE` at `HEAD` with an exact `match.desc` and no `storeField`. Both reject methods containing `PUTFIELD` or `PUTSTATIC` to avoid bypassing state updates.
- **`EMPTY_READER`** — With `RETURN_VALUE`, `value: { preset: EMPTY_READER }` returns a fresh `BufferedReader` at EOF instead of `null`.
- **`RESOURCE_READER`** — With `RETURN_VALUE`, `value: { preset: RESOURCE_READER, pathArgument: 1 }` opens a bundled resource using the 0-based `String` argument as path. Requires an exact `match.desc` returning `BufferedReader`, at `INVOKE` with `catch: java/lang/Exception`; cannot be nested or combined with `storeField` (see [Alex’s Caves](../src/main/rules/alexscaves.yaml)).
- **`setFields`** — At `HEAD`, `action: { type: RETURN_VOID, setFields: [{ name: initialized, value: true }] }` writes declared fields in order (each at most once) before returning (see [Steam ’n’ Rails](../src/main/rules/railways.yaml)). Values can be literals, presets, or `{ field: <name> }` copying a field with the same descriptor (see [Enigmatic Legacy](../src/main/rules/enigmaticlegacy.yaml)).
- **`ifNull`** — Pair `ifNull: <field>` with `setFields` to run the writes only when that reference is `null` (the method still returns). See [TenshiLib](../src/main/rules/tenshilib.yaml).
- **`ifEmpty`** — Like `ifNull`, guards the whole `setFields` group, not the return. Writes only when the field is non-null and empty. Use one guard, not both. Supported declared types: `java.util.Map`, `Collection`, `List`, `Set`, `HashMap`, `ArrayList` and `HashSet`.
- **`SINGLETON_MAP`** — Only as a direct `setFields` value for a field declared as `java.util.Map`. Creates an immutable one-entry map. Each operand is a string (including `""`) or a reference field declared on the target class with the same static modifier as the method. Use `classMatch.fields` to pin source descriptors: generic map types are erased.

```yaml
action:
  type: RETURN_VOID
  ifEmpty: ALL_COSMETICS
  setFields:
    - name: ALL_COSMETICS
      value: { preset: SINGLETON_MAP, key: "", value: { field: NONE } }
```

- **`storeField`** — With `RETURN_VALUE` at `HEAD` of an instance method, stores the return value in a declared non-static, non-final field with matching descriptor and returns it (see [Exposure](../src/main/rules/exposure.yaml)).
