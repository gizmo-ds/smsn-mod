# 编写补丁规则

[English](patch-rules.md) | **简体中文** · [贡献指南](../CONTRIBUTING.zh-CN.md) · [README](../README.zh-CN.md)

以下路径和命令均相对于仓库根目录。完整贡献流程、模组版本选择和译名约定见[贡献指南](../CONTRIBUTING.zh-CN.md)。

## 文件与 Schema

- 在 `src/main/rules/*.yaml` 编写规则，每个文件为一个 YAML 文档。所有构建共用同一套规则，编译到 JAR 的 `META-INF/smsn/patches.json`。
- JVM 描述符、版本号、摘要和字符串常量须加引号。不支持 YAML 锚点、别名、合并键和显式标签。
- 在 IDE 的 JSON Schema 映射中将 [schema.json](../src/main/rules/schema.json) 关联到 `src/main/rules/*.yaml`，即可启用补全和语法检查。
- 禁用的补丁保存在 `disabledPatches` 中：规则补丁为 `modId:patch_id`，Mixin 补丁为完整类名（游戏内悬停可查看）。

## Gradle 任务

输入的 JAR 只作为数据读取，不会加入任何类路径。

| 任务 | 用途 | 常用参数 |
| --- | --- | --- |
| `inspectMod` | 扫描单个 JAR，在 `build/reports/smsn/inspectMod/<modId>/` 生成 `report.txt` 和草稿 `<modId>.yaml` | `-PmodJar=<jar>`、`-PtargetClass=<完整类名>`、`-Pmethod=<方法名>`、`-PmodId=<id>` |
| `validateRules` | 由代码校验规则结构、来源、合并后的变体、配置字段、谓词和返回类型，不运行 JSON Schema 校验 | `-Pplatform=<目标>`、`-PrulesDir=<目录>` |
| `verifyRules` | 在内存中应用规则，仅对改写过的类用 ASM 检查字节码和数据流 | `-PmodJar=<jar>`、`-Pplatform=<目标>`、`-Pside=CLIENT\|SERVER`、`-PrulesDir=<目录>`、`-PmodId=<id>`、`-PstrictSource=true` |
| `generateModDocs` | 生成 [mods.md](mods.md) 和 [mods.zh-CN.md](mods.zh-CN.md) | — |
| `validateModDocs` | 校验 [mods.yaml](mods.yaml) 与生成的支持列表是否同步 | — |

```sh
./gradlew inspectMod -PmodJar=/path/to/Mod.jar
./gradlew inspectMod -PmodJar=/path/to/Placebo.jar \
  -PtargetClass=dev.shadowsoffire.placebo.patreon.WingsManager -Pmethod=init
./gradlew validateRules
./gradlew verifyRules -Pplatform=1.20.1-forge -PmodJar=/path/to/Mod.jar
./gradlew generateModDocs validateModDocs
```

- **`inspectMod`** 将网络调用（含 `HttpRequest.get`/`head` 封装）、URL 字面量和线程启动标为线索，版本已知时自动记录版本、文件名和 SHA-256。草稿不带条件，每个重载单独生成。工具可依据直接返回的回退值推断 `ARGUMENT` 或 `EMPTY_ENUM_SET`，也可识别 `<clinit>` 中符合 `SKIP_STATIC_REFRESH` 的可选刷新。无法确定回退方式的候选请查看 `report.txt`。复制到 `src/main/rules/` 前请审核适用端、条件和跳过的代码。
- **`verifyRules`** 默认使用当前激活的 Stonecutter 目标和 `-Pside=CLIENT`。它会按 SHA-256 核对 `sources`（输出 `MATCH` 或 `UNKNOWN`；加 `-PstrictSource=true` 会在 `UNKNOWN` 时失败），并输出注入位置和返回预设，或未匹配的签名、类约束和调用点。不检查外部类链接，也不会启动 Minecraft。
- 调试草稿时可用 `-PrulesDir=<目录>` 指向外部目录；JAR 声明多个模组时用 `-PmodId=<id>` 指定目标模组。

## 来源 JAR

- 顶层 `sources` 记录分析所用的 JAR（仅作来源元数据，构建时会从 `patches.json` 移除）。键名须符合 `[a-z][a-z0-9_-]*`，每条包含加引号的 `version`、64 位十六进制 `sha256` 和可选的 `artifact`（不含路径的原始文件名）。
- 补丁或变体通过 `source` 引用单个来源 ID 或无重复非空列表（变体覆盖补丁；不可写在 `defaults` 中；仅有一个来源时可省略）。参见 [Placebo](../src/main/rules/placebo.yaml)。
- `validateRules` 会拒绝格式错误或无效引用，并对重复摘要或未使用来源发出警告。

## 支持列表

- 在 [mods.yaml](mods.yaml) 中按主模组 ID 维护项目链接和双语说明（不要重复登记别名），模组显示名来自语言文件的 `smsn.mod.<id>`。
- [支持列表](mods.zh-CN.md) 自动汇总所有 Stonecutter 目标的规则和手写 Mixin。修改输入后运行 `generateModDocs`，并用 `validateModDocs` 检查同步。

## 规则写法

- **补丁 ID、`targets` 与 `variants`** — 需同时生效的操作用不同补丁 ID；仅类名不同时用 `targets`；互斥实现放在同一 ID 的 `variants` 下（参见 [FancyToasts](../src/main/rules/fancytoasts.yaml)）。匹配以类为单位：同一类命中多个方法或变体会报歧义，不同类可各自应用。
- **`defaults`** — 在规则内共享 `target`/`targets`、`classMatch`、`match`、`when`、`at` 和 `action`。覆盖顺序：`defaults` → 补丁 → 变体。仅 `match` 按键合并，其余字段直接替换（`target` 与 `targets` 互斥替换）。参见 [Placebo](../src/main/rules/placebo.yaml)。
- **匹配条件** — 用 `match.desc`、`match.contains`、`match.absent` 匹配方法；用 `classMatch.fields` 和 `classMatch.methods`（`name`，可选 `desc`、`static`）要求目标类声明指定成员（全部存在才匹配）。参见 [Aquamirae](../src/main/rules/aquamirae.yaml)。
- **多个目标类** — 方法移到其他类后，原类可以保留。运行时如果某个目标类里没有对应的方法名，会直接跳过不报警告（非可选补丁会记一条 `DEBUG` 日志）。除非补丁可选，`verifyRules` 要求至少一个目标类匹配；同名方法签名不兼容或结构检查失败仍会报错。
- **`optional: true`** — 仅在功能本身可能不存在时使用。允许缺少类或方法名，但同名方法签名不兼容或结构检查失败仍会报错。
- **`modAliases`** — 同一模组的别名 ID。仅注册一次补丁，`disabledPatches` 始终使用规范 `modId`。
- **`side`** — `side: "CLIENT"` 排除独立服务端。其余情况仅按结构匹配，不按模组版本选择补丁。
- **合并后的类型约束** — `RETURN_VALUE` 须通过 `match.desc` 或 `match.returns` 指定非 `void` 返回类型。`when.testArgument` 仅适用于 `HEAD`，须提供完整的 `match.desc`，且从 0 开始的参数索引必须指向 `String` 参数。
- **`at.catch`** — `INVOKE` 仅在调用不受异常处理器保护时省略 `catch`。显式声明时，须有至少一个处理器覆盖调用点，且所有覆盖该点的处理器都须与声明类型完全一致。不允许捕获全部异常的处理器或 `java/lang/Throwable`。
- **异常处理** — 运行时补丁不兼容或同一方法存在多个冲突补丁，会记录警告并跳过该方法（不影响其他方法）；`verifyRules` 遇到缺失必需补丁、歧义、不安全改写、改写过的类中存在无效字节码或零匹配时会直接失败。

## 动作说明

- **`SKIP_INVOKE`** — 对接收者和参数求值后跳过 `void` 调用。支持静态、接口和受限的 `INVOKEVIRTUAL` 调用（所属类须为目标类本身，或目标类直接继承 `java.lang.Object` 且所属类非 `java.lang.Object`，因为不解析外部类无法校验 `protected` 权限）。
- **构造方法** — `match.method: "<init>"` 必须指定完整的 `(...)V` 描述符，且仅允许 `SKIP_INVOKE` 跳过普通调用。不能跳过父类或其他构造方法调用，也不能从构造方法提前返回。
- **`SKIP_STATIC_REFRESH`** — 仅适用于静态 `<clinit>()V`，要求先调用工厂方法创建默认值，在单个 `try` 中无分支地更新该值，捕获异常后打印堆栈，最后写入唯一的静态字段。`classMatch.fields` 须指定一个字段的 `name`、`desc` 和 `static: true`。此动作要求 `match.contains` 按顺序列出工厂方法和 `try` 中的所有普通调用（含构造方法）。拦截时直接跳到原有赋值处，保留 `final`。遇到额外写入、调用或不符合该结构的控制流时跳过补丁。参见 [HammerLib](../src/main/rules/hammerlib.yaml)。
- **`ARGUMENT`** — `value: { preset: ARGUMENT, index: 0 }` 原样返回第一个参数。索引从 0 开始，不计 `this`，`long` 或 `double` 各算一个参数。参数描述符须与返回值描述符完全一致。
- **`EMPTY_ENUM_SET`** — `value: { preset: EMPTY_ENUM_SET, enumType: example/Outer$Flag }` 返回新的空 `EnumSet`，要求原方法已使用对应的类字面量调用 `EnumSet.noneOf`。此预设和 `ARGUMENT` 均仅用于 `HEAD` 处的顶层 `RETURN_VALUE`，须指定完整 `match.desc`，不可与 `storeField` 同用。两者都会拒绝含 `PUTFIELD` 或 `PUTSTATIC` 的方法，以免跳过状态更新。
- **`EMPTY_READER`** — 在 `RETURN_VALUE` 中使用 `value: { preset: EMPTY_READER }`，返回已到末尾的空 `BufferedReader`，而非 `null`。
- **`RESOURCE_READER`** — 在 `RETURN_VALUE` 中使用 `value: { preset: RESOURCE_READER, pathArgument: 1 }`，以从 0 开始的第 N 个 `String` 参数为路径打开内置资源。须指定返回 `BufferedReader` 的完整 `match.desc`，且仅用于带 `catch: java/lang/Exception` 的 `INVOKE`，不可嵌套或与 `storeField` 同用（参见 [Alex’s Caves](../src/main/rules/alexscaves.yaml)）。
- **`setFields`** — 在 `HEAD` 使用 `action: { type: RETURN_VOID, setFields: [{ name: initialized, value: true }] }`，按顺序写入目标类声明的字段（每个字段最多一次）后返回（参见 [Steam ’n’ Rails](../src/main/rules/railways.yaml)）。值支持字面量、预设值，或 `{ field: <字段名> }` 复制同描述符字段（参见 [Enigmatic Legacy](../src/main/rules/enigmaticlegacy.yaml)）。
- **`ifNull`** — 在 `setFields` 同级指定 `ifNull: <字段名>`，仅当该引用为 `null` 时执行整组写入（方法照常返回）。参见 [TenshiLib](../src/main/rules/tenshilib.yaml)。
- **`ifEmpty`** — 与 `ifNull` 互斥，只控制整组 `setFields` 写入，不影响提前返回。仅当字段非 `null` 且为空时写入。支持声明类型为 `java.util` 下的 `Map`、`Collection`、`List`、`Set`、`HashMap`、`ArrayList` 或 `HashSet`。
- **`SINGLETON_MAP`** — 仅作为 `setFields` 的直接写入值，为声明类型是 `java.util.Map` 的字段创建只含一个条目的不可变映射。键和值均可用字符串（含空串）或目标类声明的引用类型字段，字段与方法的静态性须一致。由于泛型会被擦除，建议用 `classMatch.fields` 限定源字段描述符。

```yaml
action:
  type: RETURN_VOID
  ifEmpty: ALL_COSMETICS
  setFields:
    - name: ALL_COSMETICS
      value: { preset: SINGLETON_MAP, key: "", value: { field: NONE } }
```

- **`storeField`** — 在实例方法 `HEAD` 的 `RETURN_VALUE` 中设置，将返回值存入目标类声明的非 `static`、非 `final` 且描述符完全匹配的字段并返回（参见 [Exposure](../src/main/rules/exposure.yaml)）。
