package dev.aika.smsn.patch;

import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.List;

/** One logical patch, restricted to the variants eligible for this target class. */
record Patch(String id, List<Variant> variants, boolean optional) {
    Patch(String id, List<Variant> variants) {
        this(id, variants, false);
    }

    record Match(Variant variant, MethodNode method, MethodInsnNode call) {}

    // Optionality covers absence only, independent of class, signature and instruction constraints.
    boolean hasTargetMethod(ClassNode target) {
        for (Variant variant : variants) {
            for (MethodNode method : target.methods) {
                if (variant.method().equals(method.name)) return true;
            }
        }
        return false;
    }

    Match select(ClassNode target) {
        Match found = null;
        for (Variant variant : variants) {
            if (variant.classMatch() != null && !variant.classMatch().matches(target)) continue;
            for (MethodNode method : target.methods) {
                if (!variant.matches(method)) continue;
                InvokePoint at = variant.invoke();
                MethodInsnNode call = at == null ? null : at.locate(method);
                if (at != null && call == null) continue;
                if (found != null) {
                    throw new IllegalArgumentException("Ambiguous variants or methods: "
                            + found.method().name + found.method().desc + " and " + method.name + method.desc);
                }
                found = new Match(variant, method, call);
            }
        }
        return found;
    }
}
