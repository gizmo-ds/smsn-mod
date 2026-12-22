import java.util.jar.JarFile

val selectedPlatform = providers.gradleProperty("platform")
val activePlatform = providers.fileContents(layout.projectDirectory.file("versions/current"))
    .asText.map { it.trim() }

fun platformTask(platform: String, task: String): String {
    require(subprojects.any { it.name == platform }) {
        "Unknown -Pplatform=$platform. Choose one of: ${subprojects.joinToString { it.name }}"
    }
    return ":$platform:$task"
}

tasks.register("inspectMod") {
    group = "smsn"
    description = "Inspect -PmodJar and write a method report and rule draft without loading the mod"
    val output = layout.buildDirectory.dir("reports/smsn/inspectMod")
    val classFilter = providers.gradleProperty("targetClass").orNull
    val methodFilter = providers.gradleProperty("method").orNull
    doLast {
        val target = project.modInput()
        val dir = output.get().asFile.resolve(target.id)
        dir.mkdirs()
        val draft = dir.resolve("${target.id}.json")
        draft.delete()
        JarFile(target.file, false).use { jar -> inspectMod(jar, target.id, dir, classFilter, methodFilter) }
        logger.lifecycle("Method report: ${dir.resolve("report.txt")}")
        if (draft.isFile) {
            logger.lifecycle("Rule draft (review before use): $draft")
        } else {
            logger.lifecycle(
                "No candidate methods. Use -PtargetClass=<class> or -Pmethod=<name> to narrow the search."
            )
        }
    }
}

tasks.register("validateRules") {
    group = "verification"
    description = "Validate rules across all builds or one -Pplatform=<minecraft>-<loader>"
    val selected = selectedPlatform.orNull
    if (selected == null) dependsOn(subprojects.map { "${it.path}:validateRuleIndex" })
    else dependsOn(platformTask(selected, "validateRuleIndex"))
}

tasks.register("verifyRules") {
    group = "verification"
    description = "Apply rules in memory to -PmodJar and verify the resulting bytecode on -Pplatform (default: active)"
    dependsOn(platformTask(selectedPlatform.orElse(activePlatform).get(), "verifyRuleIndex"))
}
