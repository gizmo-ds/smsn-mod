package dev.aika.smsn.patch;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;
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
                                + match.method().desc + " at " + point(match.variant())
                                + " -> " + match.variant().action());
                    });
                    verifyBytes(target);
                    if (matches.isEmpty()) continue;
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
        return target.name + " " + patch.variants().stream()
                .map(v -> v.method() + (v.desc() == null ? "(*)" : v.desc()) + " at " + point(v)).toList();
    }

    private static String point(Variant variant) {
        InvokePoint call = variant.invoke();
        return call == null ? "HEAD" : "INVOKE " + call.owner() + "." + call.name() + call.desc();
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
