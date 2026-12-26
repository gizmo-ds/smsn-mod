import dev.kikugie.semver.data.SemanticVersion
import org.gradle.api.artifacts.ExternalModuleDependency

plugins {
    id("java-library")
    id("maven-publish")
    id("me.modmuss50.mod-publish-plugin")
}

val (xVersion, loader) = name.split('-', limit = 2)
val modVersionString = "mod.version"()
val modVersion = SemanticVersion.parse(modVersionString)
val isSnapshot = modVersionString.uppercase().endsWith("-SNAPSHOT")

group = "mod.group"()
version = "${modVersionString.removeSuffix("-SNAPSHOT")}-${sc(project).current.version}"
base.archivesName = "${"mod.id"()}-$loader"

val generateRules = tasks.register<GenerateRules>("generateRules") {
    group = "build"
    description = "Generates the SMSN patch index and target mixins"
    rules.from(rootProject.fileTree("src/main/rules") { include("*.yaml") })
    javaDirectory.set(layout.buildDirectory.dir("generated/smsn/rules/java"))
    resourceDirectory.set(layout.buildDirectory.dir("generated/smsn/rules/resources"))
}

// Older Mod Menu and Forge releases lack a writable update-check setting.
val hasVersionWarning = sc(project).current.parsed >= "1.20.1"
sourceSets.main {
    if (!hasVersionWarning) {
        java.exclude("**/VersionCheckWarningScreen.java")
    }
    java.srcDir(generateRules.flatMap { it.javaDirectory })
    resources.srcDir(generateRules.flatMap { it.resourceDirectory })
}

// Keep the offline verifier and its dependencies out of the mod and the game's runtime classpath.
val ruleTools = sourceSets.create("ruleTools")
val rulesDir = providers.gradleProperty("rulesDir").orNull
val toolIndex = if (rulesDir == null) generateRules else tasks.register<GenerateRules>("generateToolRules") {
    val directory = rootProject.file(rulesDir)
    rules.from(rootProject.fileTree(directory) { include("*.yaml") })
    javaDirectory.set(layout.buildDirectory.dir("generated/smsn/toolRules/java"))
    resourceDirectory.set(layout.buildDirectory.dir("generated/smsn/toolRules/resources"))
}

fun registerRuleTool(
    name: String, verify: Boolean, rules: TaskProvider<GenerateRules> = toolIndex
) = tasks.register<JavaExec>(name) {
    val index = rules.flatMap { it.resourceDirectory.file(RULE_INDEX) }
    inputs.file(index)
    classpath = ruleTools.runtimeClasspath
    mainClass.set("dev.aika.smsn.patch.RuleTool")
    val side = providers.gradleProperty("side").orElse("CLIENT")
    val strictSource = providers.gradleProperty("strictSource").orElse("false")
    doFirst {
        args(project.name, index.get().asFile.absolutePath)
        if (verify) {
            val mod = project.modInput()
            verifySource(mod, rules.get().rules.files, index.get().asFile, strictSource.get(), logger)
            args(mod.file.absolutePath, mod.id, side.get().uppercase())
        }
    }
}

val validateRuleIndex = registerRuleTool("validateRuleIndex", false)
registerRuleTool("verifyRuleIndex", true)

// Tests always exercise the bundled index, even when -PrulesDir points the tools at drafts.
val validateBundledRules = if (rulesDir == null) validateRuleIndex
    else registerRuleTool("validateBundledRules", false, generateRules)

dependencies {
    add(ruleTools.implementationConfigurationName, sourceSets.main.get().output)
    add(ruleTools.implementationConfigurationName, "org.ow2.asm:asm-util:9.9.1")
    add(ruleTools.runtimeOnlyConfigurationName, "org.ow2.asm:asm-commons:9.9.1")
    add(ruleTools.implementationConfigurationName, "com.google.code.gson:gson:2.10.1")
    add(ruleTools.runtimeOnlyConfigurationName, "org.slf4j:slf4j-api:2.0.17")

    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    testImplementation("org.ow2.asm:asm-commons:9.9.1")
    if (!isFabric) {
        // ModDevGradle supplies game libraries only to the main source set.
        testImplementation("org.ow2.asm:asm-analysis:9.9.1")
        testImplementation("com.google.code.gson:gson:2.10.1")
        testRuntimeOnly("org.slf4j:slf4j-api:2.0.17")
    }
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.13.4")

    sc(project).properties.rawOrNull("deps", "integrations")?.asList()?.map(Any::toString)?.forEach { coordinate ->
        val config = if (isNeoForge) "compileOnly" else "modCompileOnly"
        val dep = (dependencies.create(coordinate) as ExternalModuleDependency).apply { isTransitive = false }
        dependencies.add(config, dep)
    }
}

tasks {
    test {
        dependsOn(validateBundledRules)
        useJUnitPlatform()
    }
    withType<Jar> {
        inputs.property("mod_id", "mod.id"())

        listOf("LICENSE", "NOTICE", "LICENSE.txt", "NOTICE.txt").forEach { p ->
            from(rootProject.file(p)) {
                rename { "${"mod.id"()}-$it" }
            }
            from(rootProject.file(kotlin.io.path.Path(".custom", p))) {
                rename { "${"mod.id"()}-$it" }
            }
        }
    }

    processResources {
        rootProject.file(".custom/assets/logo.png").let {
            if (it.exists()) from(it) { rename { "${"mod.id"()}_logo.png" } }
            else from(rootProject.file("assets/logo.png")) { rename { "${"mod.id"()}_logo.png" } }
        }

        fun MutableMap<String, String>.register(key: String, value: String) {
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("mod_id", "mod.id"())
            register("mod_name", "mod.name"())
            register("mod_version", modVersionString.removeSuffix("-SNAPSHOT"))
            register("mod_license", "mod.license"())
            register("minecraft_compat", "mod.mc_compat"())
            register("java_version", requiredJava.majorVersion)
            sc(project).properties.getOrNull("deps.cloth_config_min")?.let { register("cloth_config_min", it) }
            sc(project).properties.getOrNull("deps.neoforge_min")?.let { register("neoforge_min", it) }
            sc(project).properties.getOrNull("deps.modmenu")?.let { register("modmenu", it) }
            if (isFabric) register("fabric_api", "deps.fabric_api"())
            if (isForge) {
                register("forge_min", "deps.forge"().substringAfter('-').substringBefore('.'))
                register("pack_format", "mod.pack_format"())
                register("data_pack_format", "mod.data_pack_format"())
            }
        }

        filesMatching(
            listOf("fabric.mod.json", "pack.mcmeta", "META-INF/mods.toml", "META-INF/neoforge.mods.toml")
        ) {
            expand(props) { escapeBackslash = true }
        }

        filesMatching("*.mixins.json") {
            expand("java" to "JAVA_${requiredJava.majorVersion}")
        }
    }

    // https://github.com/projectlombok/lombok/issues/3852#issuecomment-3408877430
    if ((requiredJava.toClassVersion() - 44) >= 24) {
        withType<JavaCompile>().configureEach {
            options.forkOptions.jvmArgs?.add("--sun-misc-unsafe-memory-access=allow")
        }
    }

    withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release.set(requiredJava.majorVersion.toInt())
    }

    named<JavaCompile>("compileJava") {
        options.debugOptions.debugLevel = "lines,source"
    }

    val collectedLibs = rootProject.layout.buildDirectory.dir("libs/${"mod.version"()}")

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", "mod.version"())
        into(collectedLibs)
    }

    named<Delete>("clean") {
        delete(collectedLibs)
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            artifactId = "${"mod.id"()}-$loader"
            groupId = "mod.group"()
            version = listOf(
                modVersion.components.joinToString("."),
                xVersion, modVersion.preRelease
            ).filter { it.isNotBlank() }.joinToString("-")

            from(components["java"])
        }
    }
}

val curseProjectId = sc(project).properties.getOrNull("mod.curseProjectId")?.takeIf(String::isNotBlank)
val modrinthProjectId = sc(project).properties.getOrNull("mod.modrinthProjectId")?.takeIf(String::isNotBlank)

publishMods {
    dryRun.set(providers.gradleProperty("publishMods.dryRun").map { value ->
        when (value) {
            "true" -> true
            "false" -> false
            else -> error("publishMods.dryRun must be 'true' or 'false', got: '$value'")
        }
    }.orElse(true))

    type.set(if (isSnapshot) ALPHA else STABLE)
    modLoaders.add(loader)
    displayName.set("$modVersionString $loader $xVersion")
    changelog.set(providers.provider {
        if (isSnapshot) {
            buildString {
                appendLine("> This is a snapshot build and may be unstable.")
                rootProject.changelogSection("Unreleased")?.let {
                    appendLine()
                    append(it)
                }
            }
        } else {
            rootProject.changelogSection(modVersionString) ?: ""
        }
    })

    if (curseProjectId != null) {
        curseforge {
            projectId.set(curseProjectId)
            accessToken.set(
                providers.environmentVariable("CURSEFORGE_TOKEN")
                    .orElse(providers.gradleProperty("CURSEFORGE_TOKEN"))
            )

            compatibleVersions.forEach { minecraftVersions.add(it) }
            changelogType.set("markdown")
        }
    }

    if (modrinthProjectId != null) {
        modrinth {
            projectId.set(modrinthProjectId)
            accessToken.set(
                providers.environmentVariable("MODRINTH_TOKEN")
                    .orElse(providers.gradleProperty("MODRINTH_TOKEN"))
            )

            compatibleVersions.forEach {
                minecraftVersions.add(if (it.endsWith("-snapshot")) sc(project).current.version else it)
            }
        }
    }
}

afterEvaluate {
    tasks.named<Copy>("buildAndCollect") {
        from(modJar)
    }
    publishMods {
        file.set(modJar)
    }
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion)
    }
}

operator fun String.invoke(): String = project.ext[this] as? String ?: error("No property \"$this\"")
