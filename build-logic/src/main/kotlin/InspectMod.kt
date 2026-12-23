import org.objectweb.asm.ClassReader
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.InvokeDynamicInsnNode
import org.objectweb.asm.tree.LdcInsnNode
import org.objectweb.asm.tree.MethodInsnNode
import org.objectweb.asm.tree.MethodNode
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
            "Drafts return at HEAD without a condition. Review scope, side, conditions and return values before use."
        )
        out.appendLine(
            "Unknown reference types and completed futures use null. Only the first $MAX_ORIGINS URL origins per method are shown."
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
            val id = draftId(target, method.name, ids)
            val patch = patches.addObject().put("id", id).put("target", target)
            val match = patch.putObject("match").put("method", method.name).put("desc", method.desc).put("static", isStatic)
            if (signal != null && validRuleMethod(signal.owner.replace('/', '.'), signal.name, signal.desc)) {
                match.putArray("contains").addObject().put("type", "INVOKE")
                    .put("owner", signal.owner).put("name", signal.name).put("desc", signal.desc)
            }
            patch.addReturnAction(method.desc.substringAfter(')'))
            out.appendLine("  Draft: $id")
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

private fun ObjectNode.addReturnAction(type: String) {
    if (type == "V") {
        put("action", "RETURN_VOID")
        return
    }
    val action = putObject("action").put("type", "RETURN_VALUE")
    fun preset(name: String) = action.putObject("value").put("preset", name)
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
        else -> if (type.startsWith('[')) preset("EMPTY_ARRAY") else action.putNull("value")
    }
}
