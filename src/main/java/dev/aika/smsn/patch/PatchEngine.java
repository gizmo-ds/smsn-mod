package dev.aika.smsn.patch;

import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import static org.objectweb.asm.Opcodes.*;

final class PatchEngine {

    private PatchEngine() {
    }

    private record Plan(String id, Runnable commit) {}

    static Map<String, PatchStatus> apply(ClassNode target, List<Patch> patches) {
        var log = LoggerFactory.getLogger(PatchEngine.class);
        // Only committed plans become APPLIED. Both sides of a conflict remain SKIPPED.
        Map<String, PatchStatus> results = new LinkedHashMap<>();
        for (Patch patch : patches) results.put(patch.id(), PatchStatus.UNMATCHED);
        applyPlans(target, patches, (patch, match) -> {
            if (match == null) log.warn("Skipping {}: no matching variant in {}", patch.id(), target.name);
            else results.put(patch.id(), PatchStatus.SKIPPED);
        }, (patch, error) -> {
            results.put(patch.id(), PatchStatus.SKIPPED);
            log.warn("Skipping {} in {}: {}", patch.id(), target.name, error.getMessage());
        }, results);
        return results;
    }

    static void applyChecked(ClassNode target, List<Patch> patches, BiConsumer<Patch, Patch.Match> selected) {
        applyPlans(target, patches, selected, (patch, error) -> {
            throw new IllegalArgumentException(patch.id() + ": " + error.getMessage(), error);
        }, null);
    }

    // Match against the original class. Offline verification aborts before any writes on failure.
    private static void applyPlans(ClassNode target, List<Patch> patches, BiConsumer<Patch, Patch.Match> selected,
                                   BiConsumer<Patch, IllegalArgumentException> rejected, Map<String, PatchStatus> results) {
        Map<MethodNode, Plan> plans = new LinkedHashMap<>();
        for (Patch patch : patches) {
            Patch.Match match;
            Plan plan;
            try {
                match = patch.select(target);
                if (match == null && patch.requirement() != Patch.Requirement.REQUIRED && !patch.hasTargetMethod(target)) {
                    if (results != null) {
                        if (patch.requirement() == Patch.Requirement.CANDIDATE) logMissingCandidate(patch, target.name);
                        else results.put(patch.id(), PatchStatus.NOT_APPLICABLE);
                    }
                    continue;
                }
                selected.accept(patch, match);
                if (match == null) continue;
                plan = switch (match.variant().action()) {
                    case SKIP_INVOKE -> skipInvoke(target, patch.id(), match);
                    case SKIP_STATIC_REFRESH -> skipStaticRefresh(target, patch.id(), match);
                    case RETURN_VOID, RETURN_VALUE -> earlyReturn(target, patch.id(), match);
                };
            } catch (IllegalArgumentException e) {
                rejected.accept(patch, e);
                continue;
            }

            MethodNode method = match.method();
            Plan previous = plans.putIfAbsent(method, plan);
            if (previous != null) {
                rejected.accept(patch, new IllegalArgumentException("Conflicts with " + previous.id()
                        + " at " + method.name + method.desc + ", skipping all patches for this method"));
                // Keep the first ID for diagnostics and prevent a third patch from claiming the method.
                if (previous.commit() != null) plans.put(method, new Plan(previous.id(), null));
            }
        }
        for (Plan plan : plans.values()) {
            if (plan.commit() == null) continue;
            plan.commit().run();
            if (results != null) results.put(plan.id(), PatchStatus.APPLIED);
        }
    }

    private static void logMissingCandidate(Patch patch, String target) {
        var log = LoggerFactory.getLogger(PatchEngine.class);
        if (!log.isDebugEnabled()) return;
        log.debug("No target method for {} in candidate {}: expected {}", patch.id(), target,
                patch.variants().stream().map(Variant::method).distinct().toList());
    }

    private static Plan skipStaticRefresh(ClassNode target, String id, Patch.Match match) {
        MethodNode method = match.method();
        Variant variant = match.variant();
        var refresh = StaticRefresh.inspect(target, method);
        if (!variant.classMatch().matchesDestination(refresh.field().name, refresh.field().desc)) {
            throw new IllegalArgumentException("Unexpected static refresh destination: " + refresh.field().name);
        }
        var calls = refresh.calls().stream().map(call -> new InvokePoint(call.owner, call.name, call.desc, null)).toList();
        if (!calls.equals(variant.contains())) throw new IllegalArgumentException("Unexpected static refresh call sequence");
        var guard = new InsnList();
        int stack = variant.condition().emit(guard, method);
        guard.add(new JumpInsnNode(variant.condition().expected() ? IFNE : IFEQ, refresh.join()));
        return new Plan(id, () -> {
            method.instructions.insertBefore(refresh.start(), guard);
            method.maxStack = Math.max(method.maxStack, stack);
        });
    }

    private static Plan earlyReturn(ClassNode target, String id, Patch.Match match) {
        MethodNode method = match.method();
        Variant variant = match.variant();
        MethodInsnNode call = match.call();
        Type type = Type.getReturnType(method.desc);
        InsnList guard = new InsnList();
        LabelNode branch = new LabelNode();
        boolean head = call == null;
        int stack = variant.condition().emit(guard, method);
        if (ResourceReader.matches(variant.value())) {
            int maxStack = ResourceReader.emit(target.name, method, call, guard, variant);
            return new Plan(id, () -> {
                ResourceReader.rebaseFirstFrame(target.name, method);
                method.instructions.insertBefore(call, guard);
                method.maxStack = Math.max(method.maxStack, maxStack);
            });
        }
        // HEAD branches past the return on a miss. INVOKE branches to a separate exit on a hit.
        boolean expected = variant.condition().expected();
        boolean jumpIfTrue = head ? !expected : expected;
        guard.add(new JumpInsnNode(jumpIfTrue ? IFNE : IFEQ, branch));
        InsnList out = head ? guard : new InsnList();
        if (!head) {
            out.add(branch);
            stack += InvokePoint.emitExitFrame(target.name, method, call, out);
        }
        if (variant.action() == Variant.Action.RETURN_VOID) {
            if (type.getSort() != Type.VOID) throw new IllegalArgumentException("RETURN_VOID requires void");
            if (variant.writes() != null) stack = Math.max(stack, variant.writes().emit(out, target, method));
            out.add(new InsnNode(RETURN));
        } else if (variant.storeField() != null) {
            if ((method.access & ACC_STATIC) != 0) {
                throw new IllegalArgumentException("storeField requires an instance method");
            }
            stack = Math.max(stack,
                    ReturnValue.emitStored(out, target, type, variant.value(), variant.storeField()));
        } else {
            stack = Math.max(stack, ReturnValue.emit(out, method, variant.value()));
        }
        if (head) {
            out.add(branch);
            addEntryFrame(out, target.name, method, true);
        }
        int maxStack = Math.max(method.maxStack, stack);
        return new Plan(id, () -> {
            if (head) method.instructions.insert(guard);
            else {
                method.instructions.insertBefore(call, guard);
                method.instructions.add(out);
            }
            method.maxStack = maxStack;
        });
    }

    private static Plan skipInvoke(ClassNode target, String id, Patch.Match match) {
        MethodNode method = match.method();
        MethodInsnNode call = match.call();
        PatchCondition condition = match.variant().condition();
        if (call.getOpcode() == INVOKESPECIAL || (target.access & ACC_INTERFACE) != 0) {
            throw new IllegalArgumentException("Unsupported call or target for SKIP_INVOKE");
        }
        // A protected superclass call can require a receiver typed as the current class (JVMS 4.10.1.8).
        // Without resolving the hierarchy, only a direct Object subclass rules out other ancestors.
        if (call.getOpcode() == INVOKEVIRTUAL && !call.owner.equals(target.name)
                && (!"java/lang/Object".equals(target.superName) || call.owner.equals(target.superName))) {
            throw new IllegalArgumentException("SKIP_INVOKE cannot rule out protected superclass access to "
                    + call.owner + "." + call.name + call.desc);
        }
        // A static bridge consumes exactly the same operands as the call. This keeps argument
        // evaluation, the caller's stack maps and the control flow after the call intact.
        String name = "smsn$skip$" + id.replace(':', '$');
        String desc = call.getOpcode() == INVOKESTATIC ? call.desc
                : "(L" + call.owner + ";" + call.desc.substring(1);
        for (var existing : target.methods) {
            if (name.equals(existing.name) && desc.equals(existing.desc)) {
                throw new IllegalArgumentException("Duplicate call bridge: " + name);
            }
        }
        MethodNode bridge = new MethodNode(ACC_PRIVATE | ACC_STATIC | ACC_SYNTHETIC, name, desc, null, null);
        InsnList out = bridge.instructions;
        LabelNode skip = new LabelNode();
        int stack = condition.emit(out, bridge);
        out.add(new JumpInsnNode(condition.expected() ? IFNE : IFEQ, skip));
        Type[] args = Type.getArgumentTypes(desc);
        int slot = 0;
        for (Type arg : args) {
            out.add(new VarInsnNode(arg.getOpcode(ILOAD), slot));
            slot += arg.getSize();
        }
        out.add(new MethodInsnNode(call.getOpcode(), call.owner, call.name, call.desc, call.itf));
        out.add(skip);
        // The new method has no existing frames. Keep it usable by expanded-frame visitors.
        out.add(expandedEntryFrame(null, args));
        out.add(new InsnNode(RETURN));
        bridge.maxLocals = slot;
        bridge.maxStack = Math.max(stack, slot);
        var replacement = new MethodInsnNode(INVOKESTATIC, target.name, name, desc, false);
        return new Plan(id, () -> {
            target.methods.add(bridge);
            method.instructions.set(call, replacement);
        });
    }

    static int fullFrameFormat(MethodNode method) {
        for (var insn : method.instructions) {
            if (insn instanceof FrameNode frame) return frame.type == F_NEW ? F_NEW : F_FULL;
        }
        return F_NEW;
    }

    static void addEntryFrame(InsnList out, String owner, MethodNode method, boolean originalEntry) {
        if (originalEntry) {
            for (var insn : method.instructions) {
                if (insn.getOpcode() >= 0) break;
                if (insn instanceof FrameNode) return; // e.g. a loop already branches to offset zero
            }
        }
        if (fullFrameFormat(method) == F_FULL) {
            out.add(new FrameNode(F_SAME, 0, null, 0, null));
            return;
        }
        String receiver = (method.access & ACC_STATIC) == 0 ? owner : null;
        out.add(expandedEntryFrame(receiver, Type.getArgumentTypes(method.desc)));
    }

    static FrameNode expandedEntryFrame(String receiver, Type[] args) {
        Object[] locals = new Object[args.length + (receiver == null ? 0 : 1)];
        int i = 0;
        if (receiver != null) locals[i++] = receiver;
        for (Type arg : args) {
            locals[i++] = switch (arg.getSort()) {
                case Type.OBJECT, Type.ARRAY -> arg.getInternalName();
                case Type.FLOAT -> FLOAT;
                case Type.LONG -> LONG;
                case Type.DOUBLE -> DOUBLE;
                default -> INTEGER;
            };
        }
        return new FrameNode(F_NEW, locals.length, locals, 0, null);
    }
}
