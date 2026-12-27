import dev.aika.smsn.patch.StaticRefresh
import org.objectweb.asm.ClassReader
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.*
import org.snakeyaml.engine.v2.api.Dump
import org.snakeyaml.engine.v2.api.DumpSettings
import org.snakeyaml.engine.v2.common.FlowStyle
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode
import java.io.File
import java.net.URI
import java.net.URISyntaxException
import java.util.jar.JarFile

private const val MAX_CLASS_BYTES = 16 * 1024 * 1024
private const val MAX_CALLS = 64
private const val MAX_ORIGINS = 8
private const val EXCLUDED_ACCESS = Opcodes.ACC_ABSTRACT or Opcodes.ACC_NATIVE or Opcodes.ACC_BRIDGE
private val methodOrder = compareBy<MethodNode>({ it.name }, { it.desc })

internal fun inspectMod(
    input: ModInput, output: File, classFilter: String?, methodFilter: String?,
    warn: (String) -> Unit,
) {
    val modId = input.id
    val mapper = JsonMapper()
    val rule = mapper.createObjectNode().put("schemaVersion", 1).put("modId", modId)
    val name = input.file.name
    val digest = input.file.sha256()
    val version = input.sourceVersion?.takeUnless { it.isBlank() || "\${" in it }
    if (version != null) {
        val source = rule.putObject("sources").putObject("jar1").put("version", version)
        if (name.isNotBlank() && '\\' !in name) source.put("artifact", name)
        source.put("sha256", digest)
    }
    val patches = rule.putArray("patches")
    val filtered = classFilter != null || methodFilter != null
    val report = output.resolve("report.txt")
    report.bufferedWriter().use { out ->
        out.appendLine("Mod: $modId")
        if (filtered) {
            out.appendLine("Class: ${classFilter ?: "*"}, method: ${methodFilter ?: "*"}")
        } else {
            out.appendLine(
                "Selection: network calls, Thread.start or URL literals. These are hints, not proof of network access."
            )
        }
        out.appendLine(
            "Drafts are unconditional. Review the skipped code, side, conditions and return values before use."
        )
        out.appendLine(
            "Uncertain fallbacks are report-only. Only the first $MAX_ORIGINS URL origins per method are shown."
        )
        out.appendLine()
        out.appendLine("JAR: $name (${version ?: "unknown version"})")
        out.appendLine("SHA-256: $digest")
        if (version == null) {
            val message = "Unknown version for $name; omitting its source metadata."
            out.appendLine("Warning: $message")
            warn(message)
        }
        JarFile(input.file, false).use { jar ->
            scanJar(jar, out, classFilter, methodFilter, patches)
        }
        out.appendLine("Drafted ${patches.size()} patches.")
        if (patches.size() == 0) out.appendLine("No suitable methods. No draft written.")
    }
    if (patches.size() == 0) {
        require(!filtered) {
            "No suitable methods for class=${classFilter ?: "*"}, method=${methodFilter ?: "*"}. See $report"
        }
        return
    }
    val settings = DumpSettings.builder()
        .setDefaultFlowStyle(FlowStyle.BLOCK)
        .setIndentWithIndicator(true)
        .setIndicatorIndent(2)
        .setSplitLines(false)
        .build()
    val draft = mapper.convertValue(rule, Map::class.java)
    output.resolve("$modId.yaml").writeText(Dump(settings).dumpToString(draft))
}

private fun scanJar(
    jar: JarFile, out: Appendable, classFilter: String?, methodFilter: String?, patches: ArrayNode,
) {
    val filtered = classFilter != null || methodFilter != null
    val classPath = classFilter?.replace('.', '/')?.plus(".class")
    val entries = jar.entries().asSequence()
        .filter {
            it.name.endsWith(".class") && !it.name.startsWith("META-INF/") &&
                (classPath == null || it.name == classPath)
        }
        .sortedBy { it.name }
    val ids = mutableSetOf<String>()
    val urls = linkedSetOf<String>()
    var classes = 0
    var methods = 0
    var listed = 0
    for (entry in entries) {
        require(entry.size in 1..MAX_CLASS_BYTES.toLong()) { "Invalid or oversized class: ${entry.name}" }
        val reader = jar.getInputStream(entry).use { ClassReader(it.readNBytes(entry.size.toInt())) }
        if (entry.name != "${reader.className}.class") continue
        val target = reader.className.replace('/', '.')
        val node = ClassNode()
        reader.accept(node, ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES)
        classes++
        node.methods.sortWith(methodOrder)
        for (method in node.methods) {
            if (methodFilter != null && method.name != methodFilter) continue
            methods++
            urls.clear()
            val signal = method.collectEvidence(urls)
            if (!filtered && signal == null && urls.isEmpty()) continue
            listed++
            val isStatic = method.access and Opcodes.ACC_STATIC != 0
            out.appendLine()
            out.appendLine("$target.${method.name}${method.desc} static=$isStatic")
            for (url in urls) out.appendLine("  URL literal: $url")
            method.reportInvocations(out, signal)
            if (method.access and EXCLUDED_ACCESS != 0 || method.instructions.size() == 0 ||
                !validRuleMethod(target, method.name, method.desc)) {
                out.appendLine("  Not drafted: unsupported method or selector")
                continue
            }
            val patch = patches.objectNode().put("target", target)
            val match = patch.putObject("match").put("method", method.name).put("desc", method.desc).put("static", isStatic)
            if (method.name == "<clinit>") {
                if (!patch.addRefresh(node, method, match)) {
                    out.appendLine("  Not drafted: SKIP_STATIC_REFRESH needs a single optional network refresh and a preserved fallback")
                    continue
                }
            } else {
                if (signal != null && validRuleCall(signal.owner, signal.name, signal.desc, false)) {
                    match.putArray("contains").addCall(signal)
                }
                val reason = patch.addReturnAction(method)
                if (reason != null) {
                    out.appendLine("  Not drafted: $reason")
                    continue
                }
            }
            val id = draftId(target, method.name, ids)
            patches.addObject().put("id", id).setAll(patch)
            val action = patch.path("action")
            val label = if (action.isString) action.asString() else action.path("value").path("preset").asString("RETURN_VALUE")
            out.appendLine("  Draft: $id ($label)")
        }
    }
    out.appendLine("Scanned $classes classes, $methods methods; listed $listed methods.")
}

private fun MethodNode.collectEvidence(urls: MutableSet<String>): MethodInsnNode? {
    var signal: MethodInsnNode? = null
    for (insn in instructions) {
        when (insn) {
            is MethodInsnNode -> if (signal == null && insn.isNetworkHint()) signal = insn
            is LdcInsnNode -> collectUrls(insn.cst, urls)
            // String concatenation recipes can hold the fixed part of a URL.
            is InvokeDynamicInsnNode -> for (arg in insn.bsmArgs) collectUrls(arg, urls)
        }
    }
    return signal
}

private fun MethodNode.reportInvocations(out: Appendable, signal: MethodInsnNode?) {
    var calls = 0
    var shown = 0
    for (call in instructions) {
        if (call !is MethodInsnNode) continue
        calls++
        if (calls > MAX_CALLS && call !== signal) continue
        shown++
        val hint = if (call.isNetworkHint()) " [network hint]" else ""
        out.appendLine("  INVOKE #$calls owner=${call.owner} name=${call.name} desc=${call.desc}$hint")
    }
    if (calls > shown) out.appendLine("  ${calls - shown} additional invocations omitted")
}

private fun MethodInsnNode.isNetworkHint(): Boolean =
    (owner == "java/lang/Thread" && name == "start" && desc == "()V") ||
        (opcode == Opcodes.INVOKESTATIC && owner.endsWith("/HttpRequest") && (name == "get" || name == "head") &&
            desc == "(Ljava/lang/CharSequence;)L$owner;") ||
        owner.startsWith("java/net/") || owner.startsWith("javax/net/") || owner.startsWith("okhttp3/") ||
        owner.startsWith("org/apache/http/") || owner.startsWith("org/apache/hc/") ||
        (owner == "org/jsoup/Jsoup" && name == "connect")

private val urlOrigin = Regex("""(?i)\b(?:https?|wss?|ftp)://[^/?#\s]*""")

private fun collectUrls(value: Any?, urls: MutableSet<String>) {
    if (value !is String || urls.size >= MAX_ORIGINS || "://" !in value) return
    for (match in urlOrigin.findAll(value)) {
        // Never print raw constants, credentials, paths, queries or fragments.
        val host = try {
            URI(match.value).host
        } catch (_: URISyntaxException) {
            null
        }
        urls.add("${match.value.substringBefore(':')}://${host ?: "<unknown>"}/...")
        if (urls.size >= MAX_ORIGINS) break
    }
}

private val wordBoundary = Regex("([a-z0-9])([A-Z])")
private val separators = Regex("[^a-z0-9]+")

private fun draftId(target: String, method: String, ids: MutableSet<String>): String {
    val raw = "${target.substringAfterLast('.')}_$method"
    val words = raw.replace(wordBoundary, "$1_$2").lowercase().replace(separators, "_").trim('_')
    val base = when {
        words.isEmpty() -> "patch"
        words.first().isDigit() -> "patch_$words"
        else -> words
    }
    var id = base
    var suffix = 2
    while (!ids.add(id)) id = "${base}_${suffix++}"
    return id
}

private fun ArrayNode.addCall(call: MethodInsnNode) {
    addObject().put("type", "INVOKE").put("owner", call.owner).put("name", call.name).put("desc", call.desc)
}

private fun ObjectNode.addRefresh(owner: ClassNode, method: MethodNode, match: ObjectNode): Boolean {
    val refresh = try {
        StaticRefresh.inspect(owner, method)
    } catch (_: IllegalArgumentException) {
        return false
    }
    val field = refresh.field()
    if (!validRuleField(field.name, field.desc) || owner.fields.none {
            it.name == field.name && it.desc == field.desc && it.access and Opcodes.ACC_STATIC != 0
        }) return false
    val calls = refresh.calls()
    // A draft must not turn a registration or cleanup call into part of the skipped expression.
    if (calls.size > MAX_CALLS || calls.first().isNetworkHint() || calls.none { it.isNetworkHint() } ||
        calls.any { !validRuleCall(it.owner, it.name, it.desc, true) || (it.name != "<init>" && it.desc.endsWith(")V")) }) {
        return false
    }
    putObject("classMatch").putArray("fields").addObject()
        .put("name", field.name).put("desc", field.desc).put("static", true)
    val contains = match.putArray("contains")
    calls.forEach(contains::addCall)
    put("action", "SKIP_STATIC_REFRESH")
    return true
}

private fun AbstractInsnNode.previousCode(): AbstractInsnNode? {
    var insn = previous
    while (insn != null && insn.opcode < 0) insn = insn.previous
    return insn
}

private fun MethodNode.enumFallback(): String? {
    val calls = instructions.filterIsInstance<MethodInsnNode>().filter {
        it.opcode == Opcodes.INVOKESTATIC && !it.itf && it.owner == "java/util/EnumSet" &&
            it.name == "noneOf" && it.desc == "(Ljava/lang/Class;)Ljava/util/EnumSet;"
    }
    val call = calls.singleOrNull() ?: return null
    if (instructions.none { it.opcode == Opcodes.ARETURN && it.previousCode() === call }) return null
    val type = (call.previousCode() as? LdcInsnNode)?.cst as? Type ?: return null
    return type.takeIf { it.sort == Type.OBJECT && validRuleField("enumType", it.descriptor) }?.internalName
}

// A matching descriptor alone does not prove the argument is an existing fallback.
private fun MethodNode.returnsArgument(args: Array<Type>, index: Int): Boolean {
    var slot = if (access and Opcodes.ACC_STATIC != 0) 0 else 1
    for (i in 0 until index) slot += args[i].size
    if (slot >= maxLocals || index > 254) return false
    var returned = false
    for (insn in instructions) {
        if (insn is VarInsnNode && insn.opcode in Opcodes.ISTORE..Opcodes.ASTORE) {
            if (insn.`var` == slot || (insn.`var` + 1 == slot &&
                    (insn.opcode == Opcodes.LSTORE || insn.opcode == Opcodes.DSTORE))) return false
        }
        if (insn.opcode == Opcodes.ARETURN) {
            val load = insn.previousCode() as? VarInsnNode ?: continue
            if (load.opcode == Opcodes.ALOAD && load.`var` == slot) returned = true
        }
    }
    return returned
}

private fun ObjectNode.addReturnAction(method: MethodNode): String? {
    val type = method.desc.substringAfter(')')
    if (type == "V") {
        put("action", "RETURN_VOID")
        return null
    }
    val action = putObject("action").put("type", "RETURN_VALUE")
    fun preset(name: String) = action.putObject("value").put("preset", name)
    val args = Type.getArgumentTypes(method.desc)
    val sameType = args.indices.filter { args[it].descriptor == type && (type.startsWith('L') || type.startsWith('[')) }
    if (type == "Ljava/util/EnumSet;" || sameType.isNotEmpty()) {
        if (method.instructions.any { it.opcode == Opcodes.PUTFIELD || it.opcode == Opcodes.PUTSTATIC }) {
            return "HEAD would bypass field writes; review the network call site"
        }
        if (type == "Ljava/util/EnumSet;") {
            val enumType = method.enumFallback()
                ?: return "EMPTY_ENUM_SET needs one unambiguous EnumSet.noneOf class literal returned directly"
            preset("EMPTY_ENUM_SET").put("enumType", enumType)
        } else {
            val index = sameType.singleOrNull()?.takeIf { method.returnsArgument(args, it) }
                ?: return "ARGUMENT needs a unique, unmodified input returned directly"
            preset("ARGUMENT").put("index", index)
        }
        return null
    }
    when (type) {
        "Z", "Ljava/lang/Boolean;" -> action.put("value", false)
        "B", "C", "D", "F", "I", "J", "S", "Ljava/lang/Byte;", "Ljava/lang/Character;", "Ljava/lang/Double;",
        "Ljava/lang/Float;", "Ljava/lang/Integer;", "Ljava/lang/Long;", "Ljava/lang/Short;" ->
            action.put("value", 0)
        "Ljava/lang/String;", "Ljava/lang/CharSequence;" -> action.put("value", "")
        "Ljava/util/List;", "Ljava/util/Collection;", "Ljava/lang/Iterable;" -> preset("EMPTY_LIST")
        "Ljava/util/Set;" -> preset("EMPTY_SET")
        "Ljava/util/Map;" -> preset("EMPTY_MAP")
        "Ljava/util/ArrayList;" -> preset("EMPTY_LIST").put("mutable", true)
        "Ljava/util/HashSet;" -> preset("EMPTY_SET").put("mutable", true)
        "Ljava/util/HashMap;" -> preset("EMPTY_MAP").put("mutable", true)
        "Ljava/util/Optional;" -> preset("EMPTY_OPTIONAL")
        "Ljava/io/Reader;", "Ljava/io/BufferedReader;" -> preset("EMPTY_READER")
        "Ljava/util/concurrent/CompletableFuture;", "Ljava/util/concurrent/Future;",
        "Ljava/util/concurrent/CompletionStage;" -> preset("COMPLETED_FUTURE").putNull("value")
        else -> if (type.startsWith('[')) preset("EMPTY_ARRAY") else return "unknown reference fallback; review the caller"
    }
    return null
}
