@file:Suppress("SpellCheckingInspection")

import com.moandjiezana.toml.Toml
import com.moandjiezana.toml.TomlWriter

plugins {
    id("neoforge-mutex")
    id("smsn.platform-convention")
}

val generateModMetadataFile = tasks.register("generateModMetadataFile") {
    group = "build"
    description = "Generates Forge metadata file"

    val outputDir = layout.buildDirectory.dir("generated/smsn/resources")
    outputs.dir(outputDir)

    val inputFile = rootProject.layout.projectDirectory.file("src/main/templates/META-INF/mods.toml")
    inputs.file(inputFile)
    inputs.property("mod.id", providers.provider { "mod.id"() })
    inputs.property("mod.name", providers.provider { "mod.name"() })
    inputs.property("mod.version", providers.provider { project.version.toString() })
    inputs.property("mod.description", providers.provider { "mod.description"() })
    inputs.property("mod.license", providers.provider { "mod.license"() })
    inputs.property(
        "mod.authors",
        providers.provider { sc(project).properties.rawOrNull("mod", "authors")?.toJson()?.toString() ?: "" })
    inputs.property(
        "mod.contact",
        providers.provider { sc(project).properties.rawOrNull("mod", "contact")?.toJson()?.toString() ?: "" })

    doLast {
        val outputFile = outputDir.get().file("META-INF/mods.toml").asFile
        outputFile.parentFile.mkdirs()

        val toml = Toml().read(inputFile.asFile).toMap()
        toml.let { root ->
            root["license"] = "mod.license"()
            @Suppress("UNCHECKED_CAST")
            (root["mods"] as ArrayList<HashMap<String, Any>>)[0].let { mods ->
                mods["modId"] = "mod.id"()
                mods["version"] = project.version.toString()
                mods["displayName"] = "mod.name"()
                mods["description"] = "mod.description"().trim()
                mods["logoFile"] = "${"mod.id"()}_logo.png"
                sc(project).properties.rawOrNull("mod", "authors")?.asList()
                    ?.let { v -> mods["authors"] = v.joinToString(", ") }
                sc(project).properties.rawOrNull("mod", "contact")?.asMap()?.forEach {
                    when (it.key) {
                        "homepage" -> mods["displayURL"] = it.value.toString()
                        "issues" -> root["issueTrackerURL"] = it.value.toString()
                    }
                }
                @Suppress("UNCHECKED_CAST")
                (root["dependencies"] as HashMap<String, Any?>).let {
                    it.remove("generated-at-build-time")?.let { v -> it["mod.id"()] = v }
                }
            }
        }
        outputFile.writer().use { writer ->
            TomlWriter().write(toml, writer)
        }
    }
}

tasks {
    processResources {
        dependsOn(generateModMetadataFile)
        from(generateModMetadataFile)
        from(rootProject.file("src/main/templates/pack.mcmeta"))

        filesMatching("smsn.mixins.json") {
            filter { line ->
                if (line.trim() == "{") "{\n  \"refmap\": \"smsn.refmap.json\"," else line
            }
        }

        exclude("fabric.mod.json", "META-INF/neoforge.mods.toml")
    }
}

generateIdeaGradleRunConfigs(
    "Minecraft Client" to "runClient",
    "Minecraft Server" to "runServer",
)

operator fun String.invoke(): String = project.ext[this] as? String ?: error("No property \"$this\"")
