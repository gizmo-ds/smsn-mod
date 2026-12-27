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
    description = "Inspect -PmodJar to report candidate methods and draft a patch rule"
    val output = layout.buildDirectory.dir("reports/smsn/inspectMod")
    val classFilter = providers.gradleProperty("targetClass").orNull
    val methodFilter = providers.gradleProperty("method").orNull
    doLast {
        val input = project.modInput(inspect = true)
        val modId = input.id
        val dir = output.get().asFile.resolve(modId)
        dir.mkdirs()
        val draft = dir.resolve("$modId.yaml")
        draft.delete()
        inspectMod(input, dir, classFilter, methodFilter) { logger.warn(it) }
        logger.lifecycle("Method report: ${dir.resolve("report.txt")}")
        if (draft.isFile) {
            logger.lifecycle("Rule draft (review before use): $draft")
        } else {
            logger.lifecycle(
                "No rule draft written. Check report.txt for skipped candidates or filter with -PtargetClass or -Pmethod."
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

// All targets produce the same index. Use the active target without building the game.
val catalogPlatform = activePlatform.get()
fun catalogIndex() = project(":$catalogPlatform").tasks.named<GenerateRules>("generateRules")
    .get().resourceDirectory.file(RULE_INDEX).get().asFile

fun registerModDocs(name: String, validate: Boolean) = tasks.register(name) {
    group = if (validate) "verification" else "smsn"
    description = if (validate) "Validate mod metadata and generated lists" else "Generate bilingual supported mod lists"
    dependsOn(platformTask(catalogPlatform, "generateRules"))
    if (validate) mustRunAfter("generateModDocs")
    doLast {
        val catalog = ModCatalog(rootDir, catalogIndex())
        modDocs(rootDir, catalog, validate)
        logger.lifecycle("${catalog.patches.size} mods, ${catalog.patches.values.sumOf { it.size }} patches")
    }
}

registerModDocs("generateModDocs", false)
registerModDocs("validateModDocs", true)
