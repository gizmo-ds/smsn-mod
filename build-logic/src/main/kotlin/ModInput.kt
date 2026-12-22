import com.moandjiezana.toml.Toml
import org.gradle.api.GradleException
import org.gradle.api.Project
import tools.jackson.databind.json.JsonMapper
import java.io.File
import java.util.jar.JarFile

internal data class ModInput(val file: File, val id: String, val version: String?)

internal fun Project.modInput(): ModInput {
    val path = providers.gradleProperty("modJar").orNull?.takeIf { it.isNotBlank() }
        ?: throw GradleException("Specify the target JAR with -PmodJar=path/to/mod.jar")
    val file = rootProject.file(path)
    if (!file.isFile) throw GradleException("Mod JAR not found: $file")
    val id = providers.gradleProperty("modId").orNull
    val version = providers.gradleProperty("modVersion").orNull
    return JarFile(file, false).use { jar ->
        val mods = if (id != null && version != null) emptyMap() else readMods(jar)
        val selected = id ?: mods.keys.singleOrNull()
            ?: throw GradleException("Expected one mod in $file, found ${mods.keys}. Specify -PmodId=<id>")
        require(selected.matches(Regex("[a-z][a-z0-9_-]*"))) { "Invalid mod ID: $selected" }
        val declared = mods[selected]
        val resolved = if (declared == "\${file.jarVersion}") {
            jar.manifest?.mainAttributes?.getValue("Implementation-Version")
        } else {
            declared
        }
        ModInput(file, selected, version ?: resolved)
    }
}

private fun readMods(jar: JarFile): Map<String, String?> {
    val mods = linkedMapOf<String, String?>()
    jar.getJarEntry("fabric.mod.json")?.let { entry ->
        val json = jar.getInputStream(entry).use { JsonMapper().readTree(it) }
        json.get("id")?.let { mods[it.asString()] = json.get("version")?.asString() }
    }
    for (path in listOf("META-INF/neoforge.mods.toml", "META-INF/mods.toml")) {
        val entry = jar.getJarEntry(path) ?: continue
        val metadata = jar.getInputStream(entry).use { Toml().read(it) }
        for (mod in metadata.getTables("mods").orEmpty()) {
            val id = mod.getString("modId") ?: continue
            mods[id] = mod.getString("version")
        }
    }
    return mods
}
