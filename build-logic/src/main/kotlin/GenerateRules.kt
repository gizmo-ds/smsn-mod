import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import tools.jackson.databind.DeserializationFeature
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode
import java.util.UUID

@CacheableTask
abstract class GenerateRules : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val rules: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val javaDirectory: DirectoryProperty
    @get:OutputDirectory
    abstract val resourceDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val mapper = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build()
        val compiler = RuleCompiler()
        if (rules.isEmpty) throw GradleException("No JSON rules found. Check the rules directory.")
        for (file in rules.files.sortedBy { it.name }) {
            try {
                compiler.add(file.nameWithoutExtension, mapper.readTree(file.readText()))
            } catch (e: Exception) {
                throw GradleException("Invalid rule $file: ${e.message}", e)
            }
        }

        val javaRoot = javaDirectory.get().asFile
        val resources = resourceDirectory.get().asFile
        for (dir in listOf(javaRoot, resources)) {
            check(dir.deleteRecursively() && dir.mkdirs()) { "Cannot reset $dir" }
        }
        val packageDir = javaRoot.resolve(STUB_PACKAGE.replace('.', '/'))
        packageDir.mkdirs()
        for ((target, stub) in compiler.stubs) {
            val name = stub.substringAfterLast('.')
            packageDir.resolve("$name.java").writeText(
                """
                package $STUB_PACKAGE;

                import org.spongepowered.asm.mixin.Mixin;
                import org.spongepowered.asm.mixin.Pseudo;

                @Pseudo
                @Mixin(targets = "$target", remap = false)
                public abstract class $name {}
                """.trimIndent() + "\n"
            )
        }
        resources.resolve("smsn").mkdirs()
        resources.resolve("smsn/patches.json").writeBytes(mapper.writeValueAsBytes(compiler.patches))
    }
}

private const val STUB_PACKAGE = "dev.aika.smsn.mixin.generated"
private val scopeKeys = setOf("side", "versionRange")
private val ruleKeys = scopeKeys + setOf("schemaVersion", "modId", "modAliases", "defaults", "patches")
private val modId = Regex("[a-z][a-z0-9_-]*")
private val fieldKeys = setOf("target", "targets", "classMatch", "match", "when", "at", "action")
private val variantKeys = scopeKeys + fieldKeys
private val patchKeys = variantKeys + setOf("id", "variants", "optional")
private val classMatchKeys = setOf("fields", "methods")
private val memberKeys = setOf("name", "desc", "static")
private val invokeKeys = setOf("type", "owner", "name", "desc")
private val internalName = Regex("""[\w$]+(?:/[\w$]+)*""")
private val methodName = Regex("""[\w$-]+""")
private val fieldName = Regex("""[a-zA-Z_$][\w$]*""")
private val className = Regex("""[\w$]+(?:\.[\w$]+)+""")
private val patchId = Regex("[a-z][a-z0-9]*(?:_[a-z0-9]+)*")
private const val FIELD = """\[*(?:[BCDFIJSZ]|L[\w$]+(?:/[\w$]+)*;)"""
private val fieldDescriptor = Regex(FIELD)
private val returnType = Regex("V|$FIELD")
private val descriptor = Regex("\\((?:$FIELD)*\\)(?:V|$FIELD)")

internal fun validRuleMethod(target: String, method: String, desc: String): Boolean =
    className.matches(target) && methodName.matches(method) && descriptor.matches(desc)

private class RuleCompiler {
    private val ids = mutableSetOf<String>()
    private val modIds = mutableSetOf<String>()
    val stubs = linkedMapOf<String, String>()
    val patches = mutableListOf<ObjectNode>()

    fun add(fileName: String, rule: JsonNode) {
        rule.keys(ruleKeys)
        require(rule.path("schemaVersion").isIntegralNumber && rule.path("schemaVersion").toString() == "1") {
            "Expected schemaVersion 1"
        }
        val mod = rule.text("modId")
        require(mod == fileName && mod.matches(modId)) { "Expected file <modId>.json for $mod" }
        require(modIds.add(mod)) { "Duplicate mod ID or alias: $mod" }
        val aliases = rule.get("modAliases")?.also {
            for (alias in rule.strings("modAliases")) {
                require(alias.matches(modId) && modIds.add(alias)) {
                    "Invalid or duplicate mod alias: $alias"
                }
            }
        }
        val ruleScope = scope(rule)
        val defaults = rule.get("defaults")?.let { atPath("defaults") { PatchFields(it.keys(fieldKeys)) } }
        for ((index, entry) in rule.array("patches").withIndex()) {
            atPath("patches[$index] ${entry.path("id")}") {
                val patch = compilePatch(mod, ruleScope, entry.keys(patchKeys), defaults)
                if (aliases != null) patch.set("modAliases", aliases)
                patches.add(patch)
            }
        }
    }

    private class Scope(val side: String, val ranges: List<String>)

    private fun scope(node: JsonNode, parent: Scope? = null): Scope {
        val side = if (node.has("side")) node.text("side") else parent?.side ?: "BOTH"
        require(side == "CLIENT" || side == "BOTH") { "Invalid side '$side'" }
        require(parent?.side != "CLIENT" || side == "CLIENT") { "Cannot widen side from CLIENT to BOTH" }
        val ranges = parent?.ranges.orEmpty()
        return Scope(side, if (node.has("versionRange")) ranges + node.text("versionRange") else ranges)
    }

    private fun compilePatch(
        mod: String,
        ruleScope: Scope,
        entry: ObjectNode,
        ruleDefaults: PatchFields?,
    ): ObjectNode {
        val id = entry.text("id")
        require(id.matches(patchId)) { "Expected lower snake_case id" }
        require(ids.add("$mod:$id")) { "Duplicate patch $mod:$id" }
        val patchScope = scope(entry, ruleScope)
        val defaults = PatchFields(entry, ruleDefaults)
        val patch = entry.objectNode().put("modId", mod).put("id", id)
        entry.get("optional")?.let {
            require(it.isBoolean) { "Expected boolean optional" }
            if (it.asBoolean()) patch.put("optional", true)
        }
        val output = patch.putArray("variants")
        if (entry.has("variants")) {
            for ((index, variant) in entry.array("variants").withIndex()) {
                atPath("variants[$index]") {
                    val fields = PatchFields(variant.keys(variantKeys), defaults)
                    addVariant(output, fields, scope(variant, patchScope))
                }
            }
        } else {
            addVariant(output, defaults, patchScope)
        }
        return patch
    }

    private fun addVariant(output: ArrayNode, fields: PatchFields, scope: Scope) {
        val targets = requireNotNull(fields.targets) { "Expected target or targets" }
        val match = requireNotNull(fields.match) { "Missing match" }
        val action = requireNotNull(fields.action) { "Missing action" }
        val at = fields.at
        require(match.has("method")) { "Missing match.method" }
        val descReturn = match.get("desc")?.asString()?.substringAfter(')')
        val returns = match.get("returns")?.asString() ?: descReturn
        require(descReturn == null || descReturn == returns) { "Inconsistent return type $returns" }
        if (fields.condition?.has("testArgument") == true) {
            require(!at.isObject) { "when.testArgument requires HEAD" }
        }
        when (if (action.isString) action.asString() else action.text("type")) {
            "SKIP_INVOKE" -> require(at.isObject && at.text("desc").endsWith(")V")) {
                "SKIP_INVOKE requires a void invocation"
            }
            "RETURN_VOID" -> require(returns == null || returns == "V") { "Expected void method" }
            "RETURN_VALUE" -> {
                require(returns != "V") { "Expected non-void method" }
                if (action.has("storeField")) {
                    require(!at.isObject) { "storeField requires HEAD" }
                    require(match.get("static")?.asBoolean() != true) {
                        "storeField requires an instance method"
                    }
                    require(returns == null || returns.startsWith('L') || returns.startsWith('[')) {
                        "storeField requires a reference return type"
                    }
                }
            }
        }

        val variant = output.addObject()
        val mapping = variant.putObject("targets")
        for (target in targets) {
            val stub = stubs.getOrPut(target) {
                val suffix = UUID.nameUUIDFromBytes(target.toByteArray()).toString().replace("-", "")
                "$STUB_PACKAGE.Rule_$suffix"
            }
            mapping.put(target, stub)
        }
        variant.put("side", scope.side)
        if (scope.ranges.isNotEmpty()) {
            val ranges = variant.putArray("versionRanges")
            for (range in scope.ranges) ranges.add(range)
        }
        fields.classMatch?.let { variant.set("classMatch", it) }
        variant.set("match", match)
        fields.condition?.let { variant.set("when", it) }
        variant.set("at", at)
        variant.set("action", action)
    }
}

// Validate each declaration, even if overridden. Check relationships only on the merged variant.
private class PatchFields(entry: ObjectNode, parent: PatchFields? = null) {
    val targets: List<String>? = when {
        entry.has("target") -> {
            require(!entry.has("targets")) { "Specify only one of target or targets" }
            listOf(entry.text("target"))
        }
        entry.has("targets") -> entry.strings("targets")
        else -> null
    }?.also { require(it.all(className::matches)) { "Invalid target class: $it" } } ?: parent?.targets

    val classMatch: ObjectNode? = entry.get("classMatch")?.let {
        atPath("classMatch") { validateClassMatch(it) }
    } ?: parent?.classMatch

    val match: ObjectNode? = entry.get("match")?.let {
        val local = atPath("match") { validateMatch(it) }
        val base = parent?.match
        if (base == null) local else entry.objectNode().setAll(base).setAll(local)
    } ?: parent?.match

    val at: JsonNode = entry.get("at")?.also {
        if (it.isString) require(it.asString() == "HEAD") { "Expected HEAD or an INVOKE selector for at" }
        else atPath("at") { validateInvoke(it, allowCatch = true) }
    } ?: parent?.at ?: entry.stringNode("HEAD")

    val condition: ObjectNode? = entry.get("when")?.let {
        atPath("when") { validateCondition(it) }
    } ?: parent?.condition
    val action: JsonNode? = entry.get("action")?.also {
        atPath("action") { validateAction(it) }
    } ?: parent?.action
}

private fun validateInvoke(invoke: JsonNode, allowCatch: Boolean = false) {
    invoke.keys(if (allowCatch) invokeKeys + "catch" else invokeKeys)
    require(invoke.text("type") == "INVOKE") { "Expected INVOKE" }
    require(invoke.text("owner").matches(internalName)) { "Expected internal class name" }
    require(invoke.text("name").matches(methodName)) { "Expected exact invocation name" }
    require(invoke.text("desc").matches(descriptor)) { "Expected invocation descriptor" }
    if (invoke.has("catch")) {
        val exception = invoke.text("catch")
        require(exception.matches(internalName) && exception != "java/lang/Throwable") {
            "Expected a specific catch type, not a catch-all"
        }
    }
}

private fun validateClassMatch(node: JsonNode): ObjectNode {
    val match = node.keys(classMatchKeys)
    require(match.size() > 0) { "Expected fields or methods" }
    for (key in match.propertyNames()) {
        val method = key == "methods"
        val namePattern = if (method) methodName else fieldName
        val descPattern = if (method) descriptor else fieldDescriptor
        for ((index, member) in match.array(key).withIndex()) {
            atPath("$key[$index]") {
                member.keys(memberKeys)
                require(member.text("name").matches(namePattern)) { "Invalid member name" }
                if (member.has("desc")) {
                    require(member.text("desc").matches(descPattern)) { "Invalid descriptor" }
                }
                if (member.has("static")) {
                    require(member.path("static").isBoolean) { "Expected boolean static" }
                }
            }
        }
    }
    return match
}

private fun validateMatch(node: JsonNode): ObjectNode {
    val match = node.keys(setOf("method", "desc", "returns", "static", "contains", "absent"))
    if (match.has("method")) {
        require(match.text("method").matches(methodName)) { "Expected exact method name" }
    }
    if (match.has("static")) {
        require(match.path("static").isBoolean) { "Expected boolean match.static" }
    }
    if (match.has("desc")) {
        require(match.text("desc").matches(descriptor)) { "Invalid method descriptor" }
    }
    if (match.has("returns")) {
        require(match.text("returns").matches(returnType)) { "Invalid return type" }
    }
    for (key in listOf("contains", "absent")) {
        if (!match.has(key)) continue
        for ((index, invoke) in match.array(key).withIndex()) {
            atPath("$key[$index]") { validateInvoke(invoke) }
        }
    }
    return match
}

private fun validateCondition(node: JsonNode): ObjectNode {
    val source = if (node.has("predicate")) "predicate" else "config"
    val condition = if (node.has("testArgument")) {
        val arg = node.path("testArgument")
        require(arg.isIntegralNumber && arg.canConvertToInt() && arg.asInt() in 0..254) {
            "testArgument requires a zero-based parameter index"
        }
        node.keys(setOf("config", "testArgument"))
    } else {
        require(node.path("equals").isBoolean) { "Expected boolean when.equals" }
        node.keys(setOf(source, "equals"))
    }
    if (source == "predicate") {
        require(condition.text(source).matches(Regex("[a-z][a-zA-Z0-9]*"))) {
            "Expected a named rule predicate"
        }
    } else {
        condition.text("config")
    }
    return condition
}

private fun validateAction(action: JsonNode) {
    val type = if (action.isString) action.asString() else action.text("type")
    when (type) {
        "SKIP_INVOKE", "RETURN_VOID" -> {
            if (action.isObject) action.keys(setOf("type"))
        }
        "RETURN_VALUE" -> {
            action.keys(setOf("type", "value", "storeField"))
            if (action.has("storeField")) {
                require(action.text("storeField").matches(fieldName)) {
                    "Expected an unqualified storeField name"
                }
            }
            validateValue(action.path("value"))
        }
        else -> throw IllegalArgumentException("Unknown action $type")
    }
}

private fun validateValue(value: JsonNode) {
    if (!value.isObject) {
        require(value.isNull || value.isBoolean || value.isNumber || value.isString) {
            "Missing or invalid return value"
        }
        return
    }
    when (val preset = value.text("preset")) {
        "EMPTY_MAP", "EMPTY_SET", "EMPTY_LIST" -> {
            value.keys(setOf("preset", "mutable"))
            if (value.has("mutable")) require(value.path("mutable").isBoolean) { "Expected boolean mutable" }
        }
        "EMPTY_ARRAY", "EMPTY_OPTIONAL", "PENDING_FUTURE" -> value.keys(setOf("preset"))
        "COMPLETED_FUTURE" -> {
            value.keys(setOf("preset", "value"))
            validateValue(value.path("value"))
        }
        else -> throw IllegalArgumentException("Unknown preset $preset")
    }
}

private inline fun <T> atPath(path: String, block: () -> T): T = try {
    block()
} catch (e: IllegalArgumentException) {
    throw IllegalArgumentException("$path: ${e.message}", e)
}

private fun JsonNode.keys(allowed: Set<String>): ObjectNode {
    require(this is ObjectNode) { "Expected object, got $this" }
    for (key in propertyNames()) {
        require(key in allowed) { "Unknown field '$key'" }
    }
    return this
}

private fun JsonNode.text(key: String): String {
    val node = path(key)
    require(node.isString && node.asString().isNotBlank()) { "Expected non-empty string '$key'" }
    return node.asString()
}

private fun JsonNode.array(key: String): JsonNode {
    val array = path(key)
    require(array.isArray && array.size() > 0) { "Expected non-empty array '$key'" }
    return array
}

private fun JsonNode.strings(key: String): List<String> {
    val strings = array(key).asIterable().map {
        require(it.isString && it.asString().isNotBlank()) { "Invalid '$key' entry $it" }
        it.asString()
    }
    require(strings.distinct().size == strings.size) { "Duplicate '$key' entry" }
    return strings
}
