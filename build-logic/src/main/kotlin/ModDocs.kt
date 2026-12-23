import tools.jackson.databind.DeserializationFeature
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.File
import java.net.URI

private const val MOD_NAME = "smsn.mod."
private val languages = setOf("en_us", "zh_cn")

private data class DocumentedMod(
    val id: String,
    val names: Map<String, String>,
    val descriptions: Map<String, String>,
    val links: String,
    val patchCount: Int,
)

internal fun modDocs(root: File, catalog: ModCatalog, validate: Boolean) {
    val mods = loadModDocs(root, catalog)
    for (language in languages) {
        val file = root.resolve(if (language == "zh_cn") "docs/mods.zh-CN.md" else "docs/mods.md")
        val page = renderModDocs(language, mods)
        if (file.isFile && file.readText() == page) continue
        check(!validate) { "$file is missing or out of date. Run generateModDocs." }
        file.writeText(page)
    }
}

private fun loadModDocs(root: File, catalog: ModCatalog): List<DocumentedMod> {
    val ids = catalog.patches.keys
    val metadata = readYaml(root.resolve("docs/mods.yaml"))
    metadata.requireKeys("docs/mods.yaml", ids)

    val mapper = JsonMapper.builder().enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY).build()
    val translations = languages.associateWith { language ->
        val file = root.resolve("src/main/resources/assets/smsn/lang/$language.json")
        val lang = mapper.readTree(file)
        require(lang.isObject) { "$file: expected an object" }
        lang
    }
    return ids.map { id ->
        val path = "docs/mods.yaml: $id"
        val entry = metadata.path(id)
        entry.requireKeys(path, setOf("links", "description"))
        val description = entry.path("description")
        description.requireKeys("$path.description", languages)
        val links = entry.path("links")
        require(links.isObject && !links.isEmpty) { "$path.links: expected a non-empty object" }
        val projects = links.propertyNames().sorted().joinToString(" · ") { label ->
            require(label.isNotBlank()) { "$path.links: empty link label" }
            val url = links.path(label).requiredText("$path.links.$label")
            val uri = URI.create(url)
            require(uri.scheme.equals("https", ignoreCase = true) && uri.host != null && uri.userInfo == null && uri.port <= 65535) {
                "$path.links.$label: expected an absolute HTTPS URL, got '$url'"
            }
            "[${markdown(label)}](<${url.replace("&", "&amp;")}>)"
        }
        val names = translations.mapValues { (language, lang) ->
            lang.path(MOD_NAME + id).requiredText("$language.json: $MOD_NAME$id")
        }
        val descriptions = languages.associateWith { language ->
            description.path(language).requiredText("$path.description.$language")
        }
        DocumentedMod(id, names, descriptions, projects, catalog.patches.getValue(id).size)
    }.sortedWith(compareBy<DocumentedMod, String>(String.CASE_INSENSITIVE_ORDER) { it.names.getValue("en_us") }.thenBy { it.id })
}

private fun renderModDocs(
    language: String,
    mods: List<DocumentedMod>,
): String = buildString {
    val chinese = language == "zh_cn"
    if (chinese) {
        appendLine("# 支持的模组")
        appendLine()
        appendLine("[English](mods.md) | **简体中文** · [返回简介](../README.zh-CN.md)")
        appendLine()
        appendLine("此表汇总所有构建的功能。实际可用的补丁取决于游戏版本、加载器和模组实现。")
        appendLine()
        appendLine("| 模组 | 项目链接 | 补丁说明 | 补丁数 |")
    } else {
        appendLine("# Supported mods")
        appendLine()
        appendLine("**English** | [简体中文](mods.zh-CN.md) · [README](../README.md)")
        appendLine()
        appendLine("This list covers all builds. Available patches depend on Minecraft, the loader and the installed mod's implementation.")
        appendLine()
        appendLine("| Mod | Project links | What SMSN changes | Patches |")
    }
    appendLine("| --- | --- | --- | ---: |")
    for (mod in mods) {
        val local = mod.names.getValue(language)
        val english = mod.names.getValue("en_us")
        val name = if (local == english) markdown(local) else "${markdown(local)}<br>${markdown(english)}"
        val description = markdown(mod.descriptions.getValue(language))
        appendLine("| $name | ${mod.links} | $description | ${mod.patchCount} |")
    }
}

private fun JsonNode.requireKeys(path: String, expected: Set<String>) {
    require(isObject) { "$path: expected an object" }
    val actual = propertyNames()
    require(actual == expected) { "$path: missing ${expected - actual}, unexpected ${actual - expected}" }
}

private fun JsonNode.requiredText(path: String): String {
    require(isString && asString().isNotBlank()) { "$path: expected a non-empty string" }
    return asString().trim()
}

private fun html(text: String): String = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    .replace('\r', ' ').replace('\n', ' ')

private fun markdown(text: String): String = buildString {
    for (char in html(text)) {
        if (char in "\\|`*_[]~") append('\\')
        append(char)
    }
}
