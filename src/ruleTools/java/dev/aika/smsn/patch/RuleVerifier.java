package dev.aika.smsn.patch;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicVerifier;
import org.objectweb.asm.util.CheckClassAdapter;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarFile;

final class RuleVerifier {
    private RuleVerifier() {
    }

    static int verify(Path path, Map<String, List<Patch>> byTarget, Set<String> required) throws IOException {
        Set<String> verified = new LinkedHashSet<>();
        try (var jar = new JarFile(path.toFile())) {
            for (var candidate : byTarget.entrySet()) {
                String name = candidate.getKey();
                List<Patch> patches = candidate.getValue();
                String owner = name.replace('.', '/');
                var entry = jar.getJarEntry(owner + ".class");
                if (entry == null) {
                    System.out.println("Class not found: " + name + " for " + ids(patches));
                    continue;
                }
                try (var input = jar.getInputStream(entry)) {
                    var target = new ClassNode();
                    new ClassReader(input).accept(target, ClassReader.EXPAND_FRAMES);
                    if (!owner.equals(target.name)) {
                        throw new IllegalArgumentException("Entry declares " + target.name);
                    }
                    List<Patch> matches = new ArrayList<>();
                    PatchEngine.applyChecked(target, patches, (patch, match) -> {
                        if (match == null) {
                            throw new IllegalArgumentException(
                                    "No matching variant: " + describe(target, patch));
                        }
                        matches.add(patch);
                        System.out.println("Matched " + patch.id() + ": " + name + "." + match.method().name
                                + match.method().desc + " " + point(match.variant())
                                + " -> " + action(match.variant()));
                    });
                    if (matches.isEmpty()) continue;
                    verifyBytes(target);
                    for (Patch patch : matches) verified.add(patch.id());
                    System.out.println("Verified " + name + " for " + ids(matches));
                } catch (RuntimeException | IOException e) {
                    throw new IOException("Verification failed in " + path + " for " + name + " "
                            + ids(patches) + ": " + e.getMessage(), e);
                }
            }
        }
        if (!verified.containsAll(required)) {
            Set<String> missing = new LinkedHashSet<>(required);
            missing.removeAll(verified);
            throw new IllegalArgumentException("No matching target in " + path + " for rule(s): " + missing);
        }
        if (verified.isEmpty()) throw new IllegalArgumentException("No matching patches in " + path);
        return verified.size();
    }

    private static List<String> ids(List<Patch> patches) {
        return patches.stream().map(Patch::id).toList();
    }

    private static String describe(ClassNode target, Patch patch) {
        return target.name + " " + patch.variants().stream().map(v -> describe(target, v)).distinct().toList();
    }

    private static String describe(ClassNode target, Variant variant) {
        List<String> found = new ArrayList<>();
        List<String> reasons = new ArrayList<>();
        for (var method : target.methods) {
            if (!variant.method().equals(method.name)) continue;
            boolean isStatic = (method.access & Opcodes.ACC_STATIC) != 0;
            String actual = (isStatic ? "static " : "instance ") + method.name + method.desc;
            if ((variant.desc() != null && !variant.desc().equals(method.desc))
                    || (variant.returns() != null
                        && !variant.returns().equals(Type.getReturnType(method.desc).getDescriptor()))
                    || (variant.isStatic() != null && variant.isStatic() != isStatic)) {
                found.add(actual);
            } else {
                reasons.add(actual + ": " + reason(target, variant, method));
            }
        }
        if (!reasons.isEmpty()) return String.join("; ", reasons);
        String desc = variant.desc() != null ? variant.desc() : "(*)" + (variant.returns() == null ? "" : variant.returns());
        String modifier = variant.isStatic() == null ? "" : variant.isStatic() ? "static " : "instance ";
        return "expected " + modifier + variant.method() + desc + " " + point(variant)
                + (found.isEmpty() ? ": method not found" : ", found " + found);
    }

    private static String reason(ClassNode target, Variant variant, MethodNode method) {
        if (variant.classMatch() != null && !variant.classMatch().matches(target)) return "classMatch failed";
        if ((method.access & Opcodes.ACC_ABSTRACT) != 0) return "abstract method";
        if ((method.access & Opcodes.ACC_NATIVE) != 0) return "native method";
        for (var call : variant.contains()) {
            if (!call.presentIn(method)) return "missing required call " + signature(call);
        }
        for (var call : variant.absent()) {
            if (call.presentIn(method)) return "unexpected call " + signature(call);
        }
        if (variant.invoke() != null && !variant.invoke().presentIn(method)) {
            return "missing INVOKE " + signature(variant.invoke());
        }
        return "method constraints failed";
    }

    private static String point(Variant variant) {
        if (variant.action() == Variant.Action.SKIP_STATIC_REFRESH) {
            return "before refresh try block (after fallback initialization)";
        }
        return variant.invoke() == null ? "at HEAD" : "at INVOKE " + signature(variant.invoke());
    }

    private static String signature(InvokePoint call) {
        return call.owner() + "." + call.name() + call.desc();
    }

    private static String action(Variant variant) {
        String action = variant.action().name();
        if (!(variant.value() instanceof JsonObject value)
                || !(value.get("preset") instanceof JsonPrimitive name) || !name.isString()) return action;
        String preset = name.getAsString();
        return action + " " + preset + switch (preset) {
            case "ARGUMENT" -> " index=" + value.get("index").getAsInt();
            case "EMPTY_ENUM_SET" -> " enumType=" + value.get("enumType").getAsString();
            default -> "";
        };
    }

    private static void verifyBytes(ClassNode target) {
        var writer = new ClassWriter(0);
        target.accept(writer);
        var rewritten = new ClassNode();
        // CheckClassAdapter.verify uses SimpleVerifier, which can load classes from the host.
        new ClassReader(writer.toByteArray()).accept(new CheckClassAdapter(rewritten, false), 0);
        var analyzer = new Analyzer<>(new BasicVerifier());
        for (var method : rewritten.methods) {
            try {
                analyzer.analyze(rewritten.name, method);
            } catch (AnalyzerException e) {
                throw new IllegalArgumentException("Invalid bytecode in " + method.name + method.desc
                        + ": " + e.getMessage(), e);
            }
        }
    }
}
