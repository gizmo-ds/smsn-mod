import tools.jackson.databind.json.JsonMapper
import java.io.File

internal class ModCatalog(root: File, index: File) {
    val patches: Map<String, Set<String>>

    init {
        val ids = mutableMapOf<String, MutableSet<String>>()
        val aliases = mutableMapOf<String, String>()
        for (rule in JsonMapper().readTree(index)) {
            val mod = rule.get("modId").asString()
            for (alias in rule.path("modAliases")) aliases[alias.asString()] = mod
            ids.getOrPut(mod) { mutableSetOf() }.add("$mod:${rule.get("id").asString()}")
        }

        // Read all branches before Stonecutter removes registrations for other platforms.
        val source = root.resolve("src/main/java/dev/aika/smsn/patch/PatchRegistry.java").readText()
        // Only the mod ID and Mixin name belong in the catalog, not the trailing config binding.
        val registration = Regex("""registerMixin\(\s*disabled\s*,\s*"([\w-]+)"\s*,\s*"([\w.$]+)"\s*,""")
        val mixins = registration.findAll(source).toList()
        require(mixins.isNotEmpty() && mixins.size == Regex("""registerMixin\(\s*disabled\b""").findAll(source).count()) {
            "Could not read handwritten Mixin registrations from PatchRegistry.java"
        }
        for (match in mixins) {
            val (id, name) = match.destructured
            ids.getOrPut(aliases[id] ?: id) { mutableSetOf() }.add("dev.aika.smsn.mixin.$name")
        }
        patches = ids
    }
}
