import com.moandjiezana.toml.Toml
import org.gradle.api.GradleException
import org.gradle.api.Project
import tools.jackson.databind.json.JsonMapper
import java.io.File
import java.util.jar.JarFile

private val modIdPattern = Regex("[a-z][a-z0-9_-]*")

internal data class ModInput(val file: File, val id: String, val sourceVersion: String? = null) {
    init {
        require(id.matches(modIdPattern)) { "Invalid mod ID: $id" }
    }
}

internal fun Project.modInput(inspect: Boolean = false): ModInput {
    val path = providers.gradleProperty("modJar").orNull?.takeIf { it.isNotBlank() }
        ?: throw GradleException("Specify the target JAR with -PmodJar=path/to/mod.jar")
    val file = rootProject.file(path)
    if (!file.isFile) throw GradleException("Mod JAR not found: $file")
    val id = providers.gradleProperty("modId").orNull
    if (!inspect && id != null) return ModInput(file, id)
    return JarFile(file, false).use { jar ->
        val mods = readMods(jar, inspect)
        val selected = id ?: mods.keys.singleOrNull()
            ?: throw GradleException("Expected one mod in $file, found ${mods.keys}. Specify -PmodId=<id>")
        if (!inspect) return ModInput(file, selected)
        val declared = mods[selected]
        val resolved = if (declared == "\${file.jarVersion}") {
            jar.manifest?.mainAttributes?.getValue("Implementation-Version")
        } else {
            declared
        }
        ModInput(file, selected, resolved)
    }
}

private fun readMods(jar: JarFile, inspect: Boolean): Map<String, String?> {
    val mods = linkedMapOf<String, String?>()
    jar.getJarEntry("fabric.mod.json")?.let { entry ->
        val json = jar.getInputStream(entry).use { JsonMapper().readTree(it) }
        json.get("id")?.let { id ->
            mods[id.asString()] = if (inspect) json.get("version")?.takeIf { it.isString }?.asString() else null
        }
    }
    for (path in listOf("META-INF/neoforge.mods.toml", "META-INF/mods.toml")) {
        val entry = jar.getJarEntry(path) ?: continue
        val metadata = jar.getInputStream(entry).use { Toml().read(it) }
        for (mod in metadata.getTables("mods").orEmpty()) {
            val id = mod.getString("modId") ?: continue
            mods[id] = if (inspect) mod.getString("version") else null
        }
    }
    return mods
}
