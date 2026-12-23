import org.gradle.api.logging.Logger
import tools.jackson.databind.json.JsonMapper
import java.io.File
import java.security.MessageDigest
import java.util.HexFormat

internal fun File.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    inputStream().use { input ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    return HexFormat.of().formatHex(digest.digest())
}

internal fun verifySource(mod: ModInput, rules: Set<File>, index: File, strictSource: String, logger: Logger) {
    val strict = requireNotNull(strictSource.toBooleanStrictOrNull()) { "Expected -PstrictSource=true or false" }
    // Consult the compiled aliases only if the selected ID isn't the canonical YAML filename.
    val file = rules.find { it.nameWithoutExtension == mod.id } ?: run {
        val alias = JsonMapper().readTree(index).firstOrNull { patch ->
            patch.path("modAliases").any { it.asString() == mod.id }
        }
        val canonical = alias?.path("modId")?.asString()
        rules.find { it.nameWithoutExtension == canonical }
    }
    val digest = mod.file.sha256()
    val sources = file?.let { readYaml(it).path("sources") }
    val matches = sources?.propertyNames()?.filter { id ->
        sources.path(id).path("sha256").asString().equals(digest, ignoreCase = true)
    }.orEmpty()
    val status = if (matches.isEmpty()) "UNKNOWN" else "MATCH (${matches.joinToString()})"
    logger.lifecycle("${mod.id} — Source: $status, SHA-256: $digest")
    require(!strict || matches.isNotEmpty()) { "No matching source for ${mod.id} (-PstrictSource=true)" }
}
