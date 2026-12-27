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
import org.snakeyaml.engine.v2.api.LoadSettings
import org.snakeyaml.engine.v2.composer.Composer
import org.snakeyaml.engine.v2.constructor.StandardConstructor
import org.snakeyaml.engine.v2.events.CollectionStartEvent
import org.snakeyaml.engine.v2.events.Event
import org.snakeyaml.engine.v2.events.NodeEvent
import org.snakeyaml.engine.v2.events.ScalarEvent
import org.snakeyaml.engine.v2.parser.ParserImpl
import org.snakeyaml.engine.v2.scanner.StreamReader
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode
import java.io.File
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
        val compiler = RuleCompiler { logger.warn(it) }
        if (rules.isEmpty) throw GradleException("No YAML rules found. Check the rules directory.")
        for (file in rules.files.sortedBy { it.name }) {
            try {
                compiler.add(file.nameWithoutExtension, readYaml(file))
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
        val index = resources.resolve(RULE_INDEX)
        index.parentFile.mkdirs()
        mapper.writeValue(index, compiler.patches)
    }
}

const val RULE_INDEX = "META-INF/smsn/patches.json"

private val mapper = JsonMapper()
private val settings = LoadSettings.builder().setAllowDuplicateKeys(false).build()

internal fun readYaml(file: File): JsonNode {
    val parser = RuleParser(settings, file.readText())
    val document = Composer(settings, parser).singleNode
    return mapper.valueToTree(StandardConstructor(settings).constructSingleDocument(document))
}

// Keep inheritance in defaults and variants, and require explicit null for a null return value.
private class RuleParser(settings: LoadSettings, yaml: String) : ParserImpl(settings, StreamReader(settings, yaml)) {
    override fun remove(): Unit = throw UnsupportedOperationException("remove")

    override fun next(): Event = super.next().also { event ->
        if (event is NodeEvent) require(event.anchor.isEmpty) { "YAML anchors and aliases are not supported" }
        if (event is ScalarEvent) {
            require(event.tag.isEmpty) { "Explicit YAML tags are not supported" }
            require(!event.isPlain || event.value.isNotEmpty()) { "Missing scalar; use null or \"\" explicitly" }
        }
        if (event is CollectionStartEvent) require(event.tag.isEmpty) { "Explicit YAML tags are not supported" }
    }
}

private const val STUB_PACKAGE = "dev.aika.smsn.mixin.generated"
private val ruleKeys = setOf("schemaVersion", "modId", "modAliases", "side", "sources", "defaults", "patches")
private val sourceKeys = setOf("version", "artifact", "sha256")
private val digestPattern = Regex("[a-fA-F0-9]{64}")
private val modId = Regex("[a-z][a-z0-9_-]*")
private val fieldKeys = setOf("target", "targets", "classMatch", "match", "when", "at", "action")
private val variantKeys = fieldKeys + setOf("side", "source")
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
    className.matches(target) && descriptor.matches(desc) &&
        (methodName.matches(method) || (method == "<clinit>" && desc == "()V"))

internal fun validRuleField(name: String, desc: String): Boolean =
    fieldName.matches(name) && fieldDescriptor.matches(desc)

private fun validCallName(name: String, desc: String, allowConstructor: Boolean): Boolean =
    methodName.matches(name) || (allowConstructor && name == "<init>" && desc.endsWith(")V"))

internal fun validRuleCall(owner: String, name: String, desc: String, allowConstructor: Boolean): Boolean =
    internalName.matches(owner) && descriptor.matches(desc) && validCallName(name, desc, allowConstructor)

private class RuleCompiler(private val warn: (String) -> Unit) {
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
        require(mod == fileName && mod.matches(modId)) { "Expected file <modId>.yaml for $mod" }
        require(modIds.add(mod)) { "Duplicate mod ID or alias: $mod" }
        val aliases = rule.get("modAliases")?.also {
            for (alias in rule.strings("modAliases")) {
                require(alias.matches(modId) && modIds.add(alias)) {
                    "Invalid or duplicate mod alias: $alias"
                }
            }
        }
        validateSources(mod, rule)
        val ruleSide = side(rule)
        val defaults = rule.get("defaults")?.let { atPath("defaults") { PatchFields(it.keys(fieldKeys)) } }
        for ((index, entry) in rule.array("patches").withIndex()) {
            atPath("patches[$index] ${entry.path("id")}") {
                val patch = compilePatch(mod, ruleSide, entry.keys(patchKeys), defaults)
                if (aliases != null) patch.set("modAliases", aliases)
                patches.add(patch)
            }
        }
    }

    // Provenance is authoring metadata. Never merge it into the runtime patch fields.
    private fun validateSources(mod: String, rule: JsonNode) {
        val sources = rule.get("sources")
        val declared = sources?.propertyNames().orEmpty()
        if (sources != null) {
            require(sources.isObject && declared.isNotEmpty()) { "Expected non-empty sources map" }
            val hashes = mutableMapOf<String, String>()
            for (id in declared) atPath("sources.$id") {
                require(id.matches(modId)) { "Invalid source ID '$id'" }
                val source = sources.path(id).keys(sourceKeys)
                source.text("version")
                if (source.has("artifact")) {
                    val name = source.text("artifact")
                    require('/' !in name && '\\' !in name && name != "." && name != "..") { "Expected artifact filename" }
                }
                val digest = source.text("sha256")
                require(digest.matches(digestPattern)) { "Expected 64 hexadecimal characters for sha256" }
                hashes.putIfAbsent(digest.lowercase(), id)?.let { warn("$mod: duplicate SHA-256 in sources $it and $id") }
            }
        }
        val used = mutableSetOf<String>()
        fun references(node: JsonNode): List<String>? {
            val ref = node.get("source") ?: return null
            val ids = if (ref.isString) listOf(node.text("source")) else node.strings("source")
            for (id in ids) require(id in declared) { "Unknown source '$id'" }
            return ids
        }
        val implicit = if (declared.size == 1) declared else emptySet()
        for ((index, patch) in rule.array("patches").withIndex()) atPath("patches[$index]") {
            val refs = references(patch) ?: implicit
            if (patch.has("variants")) {
                for ((i, variant) in patch.array("variants").withIndex()) atPath("variants[$i]") {
                    used.addAll(references(variant) ?: refs)
                }
            } else used.addAll(refs)
        }
        for (id in declared) if (id !in used) warn("$mod: unused source '$id'")
    }

    private fun side(node: JsonNode, parent: String = "BOTH"): String {
        if (!node.has("side")) return parent
        val side = node.text("side")
        require(side == "CLIENT" || side == "BOTH") { "Invalid side '$side'" }
        require(parent != "CLIENT" || side == "CLIENT") { "Cannot widen side from CLIENT to BOTH" }
        return side
    }

    private fun compilePatch(
        mod: String,
        ruleSide: String,
        entry: ObjectNode,
        ruleDefaults: PatchFields?,
    ): ObjectNode {
        val id = entry.text("id")
        require(id.matches(patchId)) { "Expected lower snake_case id" }
        require(ids.add("$mod:$id")) { "Duplicate patch $mod:$id" }
        val patchSide = side(entry, ruleSide)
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
                    addVariant(output, fields, side(variant, patchSide))
                }
            }
        } else {
            addVariant(output, defaults, patchSide)
        }
        return patch
    }

    private fun addVariant(output: ArrayNode, fields: PatchFields, side: String) {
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
            require(descReturn != null) { "when.testArgument requires match.desc" }
        }
        val type = if (action.isString) action.asString() else action.text("type")
        if (match.text("method") == "<init>") {
            require(type == "SKIP_INVOKE" && descReturn == "V" && !match.path("static").asBoolean(false)) {
                "Constructors require an exact void descriptor and SKIP_INVOKE"
            }
        }
        if (match.text("method") == "<clinit>" || type == "SKIP_STATIC_REFRESH") {
            val members = fields.classMatch?.path("fields")
            require(type == "SKIP_STATIC_REFRESH" && match.text("method") == "<clinit>"
                    && match.path("desc").asString("") == "()V" && match.path("static").asBoolean(false)
                    && !at.isObject && match.path("contains").size() >= 2
                    && members?.size() == 1 && members[0].path("static").asBoolean(false) && members[0].has("desc")) {
                "SKIP_STATIC_REFRESH requires static <clinit>()V, a single declared static field and ordered calls"
            }
        }
        when (type) {
            "SKIP_INVOKE" -> require(at.isObject && at.text("desc").endsWith(")V")) {
                "SKIP_INVOKE requires a void invocation"
            }
            "RETURN_VOID" -> {
                require(returns == null || returns == "V") { "Expected void method" }
                require(!action.has("setFields") || !at.isObject) { "setFields requires HEAD" }
            }
            "RETURN_VALUE" -> {
                require(returns != null) { "RETURN_VALUE requires match.desc or match.returns" }
                require(returns != "V") { "Expected non-void method" }
                val value = action.path("value")
                when (value.path("preset").asString("")) {
                    "ARGUMENT" -> {
                        require(!at.isObject && descReturn != null) { "ARGUMENT requires HEAD and match.desc" }
                        val parameters = match.text("desc").substringBefore(')')
                        val argument = fieldDescriptor.findAll(parameters).elementAtOrNull(value.path("index").asInt())
                        require(argument?.value == descReturn) { "ARGUMENT must have the exact return type" }
                    }
                    "EMPTY_ENUM_SET" -> require(!at.isObject && descReturn == "Ljava/util/EnumSet;") {
                        "EMPTY_ENUM_SET requires HEAD and match.desc returning EnumSet"
                    }
                }
                if (value.has("pathArgument")) {
                    require(at.path("catch").asString("") == "java/lang/Exception") {
                        "RESOURCE_READER requires INVOKE with catch: java/lang/Exception"
                    }
                    require(descReturn == "Ljava/io/BufferedReader;") {
                        "RESOURCE_READER requires match.desc returning BufferedReader"
                    }
                    val parameters = match.text("desc").substringBefore(')')
                    val argument = fieldDescriptor.findAll(parameters).elementAtOrNull(value.path("pathArgument").asInt())
                    require(argument?.value == "Ljava/lang/String;") {
                        "RESOURCE_READER pathArgument must select a String parameter"
                    }
                }
                if (action.has("storeField")) {
                    require(!at.isObject) { "storeField requires HEAD" }
                    require(match.get("static")?.asBoolean() != true) {
                        "storeField requires an instance method"
                    }
                    require(returns.startsWith('L') || returns.startsWith('[')) {
                        "storeField requires a reference return type"
                    }
                }
            }
        }

        val variant = output.addObject()
        val mapping = variant.putObject("targets")
        for (target in targets) {
            val stub = stubs.getOrPut(target) {
                val name = target.substringAfterLast('.').replace('$', '_')
                val suffix = UUID.nameUUIDFromBytes(target.toByteArray()).toString().replace("-", "")
                "$STUB_PACKAGE.Rule_${name}_$suffix"
            }
            mapping.put(target, stub)
        }
        variant.put("side", side)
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

private fun validateInvoke(invoke: JsonNode, allowCatch: Boolean = false, allowConstructor: Boolean = false) {
    invoke.keys(if (allowCatch) invokeKeys + "catch" else invokeKeys)
    require(invoke.text("type") == "INVOKE") { "Expected INVOKE" }
    require(invoke.text("owner").matches(internalName)) { "Expected internal class name" }
    require(validCallName(invoke.text("name"), invoke.text("desc"), allowConstructor)) {
        "Expected exact invocation name"
    }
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
        val name = match.text("method")
        require(name == "<init>" || name == "<clinit>" || name.matches(methodName)) { "Expected exact method name" }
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
            atPath("$key[$index]") {
                validateInvoke(invoke, allowConstructor = key == "contains" && match.path("method").asString("") == "<clinit>")
            }
        }
    }
    return match
}

private fun JsonNode.validateArgument(key: String) {
    val arg = path(key)
    require(arg.isIntegralNumber && arg.canConvertToInt() && arg.asInt() in 0..254) {
        "$key requires a zero-based parameter index"
    }
}

private fun validateCondition(node: JsonNode): ObjectNode {
    val source = if (node.has("predicate")) "predicate" else "config"
    val condition = if (node.has("testArgument")) {
        node.validateArgument("testArgument")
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
        "SKIP_INVOKE", "SKIP_STATIC_REFRESH" -> if (action.isObject) action.keys(setOf("type"))
        "RETURN_VOID" -> if (action.isObject) {
            action.keys(setOf("type", "setFields", "ifNull", "ifEmpty"))
            require(!action.has("ifNull") || !action.has("ifEmpty")) { "ifNull and ifEmpty are mutually exclusive" }
            for (guard in listOf("ifNull", "ifEmpty")) {
                if (!action.has(guard)) continue
                require(action.has("setFields")) { "$guard requires setFields" }
                require(action.text(guard).matches(fieldName)) { "Invalid $guard field name" }
            }
            if (action.has("setFields")) validateWrites(action.array("setFields"))
        }
        "RETURN_VALUE" -> {
            action.keys(setOf("type", "value", "storeField"))
            if (action.has("storeField")) {
                require(action.text("storeField").matches(fieldName)) {
                    "Expected an unqualified storeField name"
                }
            }
            val value = action.path("value")
            when (val preset = value.path("preset").asString("")) {
                "RESOURCE_READER", "ARGUMENT", "EMPTY_ENUM_SET" -> {
                    require(!action.has("storeField")) { "$preset cannot use storeField" }
                    if (preset == "EMPTY_ENUM_SET") {
                        value.keys(setOf("preset", "enumType"))
                        require(value.text("enumType").matches(internalName)) { "Expected internal enum class name" }
                    } else {
                        val key = if (preset == "ARGUMENT") "index" else "pathArgument"
                        value.keys(setOf("preset", key))
                        value.validateArgument(key)
                    }
                }
                else -> validateValue(value)
            }
        }
        else -> throw IllegalArgumentException("Unknown action $type")
    }
}

private fun validateWrites(writes: JsonNode) {
    val names = mutableSetOf<String>()
    for ((index, write) in writes.withIndex()) {
        atPath("setFields[$index]") {
            write.keys(setOf("name", "value"))
            val name = write.text("name")
            require(name.matches(fieldName)) { "Invalid destination field name" }
            require(names.add(name)) { "Duplicate write to $name" }
            val value = write.path("value")
            when {
                value.has("field") -> validateFieldReference(value)
                value.path("preset").asString("") == "SINGLETON_MAP" -> {
                    value.keys(setOf("preset", "key", "value"))
                    for (part in listOf("key", "value")) {
                        val item = value.path(part)
                        if (item.isString) continue // Empty strings are valid map keys and values.
                        atPath("SINGLETON_MAP.$part") { validateFieldReference(item) }
                    }
                }
                else -> validateValue(value)
            }
        }
    }
}

private fun validateFieldReference(value: JsonNode) {
    value.keys(setOf("field"))
    require(value.text("field").matches(fieldName)) { "Invalid source field name" }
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
        "EMPTY_ARRAY", "EMPTY_OPTIONAL", "EMPTY_READER", "PENDING_FUTURE" -> value.keys(setOf("preset"))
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
