@file:Suppress("unused", "SpellCheckingInspection", "UnusedReceiverParameter")

import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.dsl.RepositoryHandler
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider
import org.gradle.api.tasks.bundling.Jar
import org.gradle.kotlin.dsl.maven
import org.gradle.kotlin.dsl.named

fun sc(project: Project) = project.extensions.findByType(StonecutterBuildExtension::class.java)!!

val Project.isFabric get() = sc(project).current.project.endsWith("-fabric")
val Project.isForge get() = sc(project).current.project.endsWith("-forge")
val Project.isNeoForge get() = sc(project).current.project.endsWith("-neoforge")

val Project.requiredJava: JavaVersion
    get() = when {
        sc(this).current.parsed >= "26.1" -> JavaVersion.VERSION_25
        sc(this).current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
        sc(this).current.parsed >= "1.18" -> JavaVersion.VERSION_17
        sc(this).current.parsed >= "1.17" -> JavaVersion.VERSION_16
        else -> JavaVersion.VERSION_1_8
    }

val Project.compatibleVersions: List<String>
    get() = sc(this).properties.raw("mod.mc_releases").asList().map(Any::toString)

@Suppress("UNCHECKED_CAST")
private fun TaskProvider<*>.archiveFile(): Provider<RegularFile> =
    flatMap { it.property("archiveFile") as Provider<RegularFile> }

val Project.modJar
    get() = when {
        isFabric && sc(project).current.parsed < "26.1" -> project.tasks.named("remapJar").archiveFile()
        isForge -> project.tasks.named("reobfJar").archiveFile()
        else -> project.tasks.named<Jar>("jar").archiveFile()
    }

fun RepositoryHandler.strictMaven(url: String, alias: String, vararg groups: String) = exclusiveContent {
    forRepository { maven(url) { name = alias } }
    filter { groups.forEach(::includeGroup) }
}

/**
 * Generates IntelliJ IDEA Gradle run configurations in `.idea/runConfigurations/` matching Loom's
 * `preferGradleTask = true` format, working around ModDevGradle#353 for Stonecutter subprojects.
 */
fun Project.generateIdeaGradleRunConfigs(vararg runs: Pair<String, String>) {
    val ideaDir = rootProject.file(".idea")
    if (!ideaDir.isDirectory) return

    val runConfigsDir = ideaDir.resolve("runConfigurations").apply { mkdirs() }
    val sanitized = project.name.replace(Regex("[^A-Za-z0-9]"), "_")

    for ((displayName, taskName) in runs) {
        val filePrefix = displayName.replace(' ', '_')
        val file = runConfigsDir.resolve("${filePrefix}___${sanitized}__${project.name}.xml")
        val content = """
            <component name="ProjectRunConfigurationManager">
              <configuration default="false" name="$displayName (${project.path})" type="GradleRunConfiguration" factoryName="Gradle">
                <ExternalSystemSettings>
                  <option name="executionName" />
                  <option name="externalProjectPath" value="${'$'}PROJECT_DIR${'$'}" />
                  <option name="externalSystemIdString" value="GRADLE" />
                  <option name="scriptParameters" value="" />
                  <option name="taskDescriptions">
                    <list />
                  </option>
                  <option name="taskNames">
                    <list>
                      <option value="${project.path}:$taskName" />
                    </list>
                  </option>
                  <option name="vmOptions" />
                </ExternalSystemSettings>
                <ExternalSystemDebugServerProcess>false</ExternalSystemDebugServerProcess>
                <ExternalSystemReattachDebugProcess>true</ExternalSystemReattachDebugProcess>
                <DebugAllEnabled>false</DebugAllEnabled>
                <RunAsTest>false</RunAsTest>
                <method v="2" />
              </configuration>
            </component>
        """.trimIndent() + "\n"

        if (!file.exists() || file.readText() != content) {
            file.writeText(content)
        }
    }
}

/**
 * Extracts the body of the `CHANGELOG.md` section that belongs to the given mod version.
 */
fun Project.changelogSection(version: String): String? {
    val file = rootProject.file("CHANGELOG.md")
    if (!file.exists()) return null

    val linkDefinition = Regex("^ {0,3}\\[[^\\]]+]:\\s+\\S.*$")
    val lines = file.readLines().dropLastWhile { it.isBlank() || linkDefinition.matches(it) }
    val target = version.removeSuffix("-SNAPSHOT").removePrefix("v")
    val heading = Regex("^(#{1,6})\\s+(.+?)\\s*$")
    val versionToken = Regex("\\d+(?:\\.\\d+)*(?:[-+][0-9A-Za-z.\\-]+)?")

    var start = -1
    var level = 0
    for ((index, line) in lines.withIndex()) {
        val match = heading.find(line) ?: continue
        val title = match.groupValues[2].trim().trim('[', ']', '`')
        val titleVersion = versionToken.find(title)?.value?.removePrefix("v")
        if (titleVersion == target || title.equals(target, ignoreCase = true)) {
            start = index
            level = match.groupValues[1].length
            break
        }
    }
    if (start == -1) return null

    var end = lines.size
    for (index in start + 1 until lines.size) {
        val match = heading.find(lines[index]) ?: continue
        if (match.groupValues[1].length <= level) {
            end = index
            break
        }
    }

    return lines.subList(start + 1, end).joinToString("\n").trim().takeIf { it.isNotEmpty() }
}
